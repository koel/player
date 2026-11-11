package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentLength
import io.ktor.http.encodeURLPath
import io.ktor.http.isSuccess
import io.ktor.utils.io.readBuffer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import org.kotlincrypto.hash.sha2.SHA256
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.api.HttpResponseException
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.models.Playable
import phanan.koel.shared.session.Session
import phanan.koel.shared.storage.GetStorageContainer
import phanan.koel.shared.storage.Preferences

/**
 * Songs and episodes saved for offline playback. Files and metadata live where the Flutter app
 * kept them, so downloads made before the native app survive the update.
 */
class DownloadStore internal constructor(
    private val api: ApiClient,
    private val playableStore: PlayableStore,
    private val session: Session,
    private val preferences: Preferences,
    documentsPath: String,
    scope: CoroutineScope,
) {
    private val documents = Path(documentsPath)
    private val metadata = GetStorageContainer(documents, "Downloads")
    private val liveList = playableStore.vault.liveList()

    /** Who the current list belongs to; null while logged out, so nothing is persisted then. */
    private var owner: Owner? = null
    private var persisted: Pair<Owner, List<Playable>>? = null

    val playables: StateFlow<List<Playable>> = liveList.items

    private val downloadedIdsState = MutableStateFlow<Set<String>>(emptySet())
    val downloadedIds: StateFlow<Set<String>> = downloadedIdsState.asStateFlow()

    private val downloadingState = MutableStateFlow<Set<String>>(emptySet())
    val downloading: StateFlow<Set<String>> = downloadingState.asStateFlow()

    private val progressState = MutableStateFlow<Map<String, Double>>(emptyMap())

    /** How much of each running download has arrived, from 0 to 1, in whole percents; missing while the size is unknown. */
    val progress: StateFlow<Map<String, Double>> = progressState.asStateFlow()

    /** Downloads removed while still in progress, which must not be listed once they finish. */
    private val discardedDownloads = mutableSetOf<String>()
    private val runningFetches = mutableMapOf<String, Job>()

    init {
        load()
        scope.launch { playables.collect { persist() } }
    }

    fun isDownloaded(playable: Playable): Boolean = playable.id in downloadedIdsState.value

    fun isDownloading(playable: Playable): Boolean = playable.id in downloadingState.value

    fun localFileUrl(playable: Playable): String? {
        val owner = owner ?: return null
        if (!isDownloaded(playable)) return null
        return "file://" + owner.fileFor(playable).toString().encodeURLPath()
    }

    /** Re-reads the current user's downloads; called on start and after every login. */
    internal fun load() {
        val owner = currentOwner() ?: return reset()
        this.owner = owner

        val stored = storedPlayables(owner)
        val present = stored.filter { SystemFileSystem.exists(owner.fileFor(it)) }.distinctBy(Playable::id)
        setIds(playableStore.sync(present).map(Playable::id))
    }

    @Throws(Exception::class)
    suspend fun download(playable: Playable): Unit = onMain {
        val owner = owner ?: return@onMain
        val file = owner.fileFor(playable)
        val temporaryFile = Path("$file.part")
        discardedDownloads -= playable.id
        downloadingState.update { it + playable.id }

        try {
            SystemFileSystem.createDirectories(owner.directory)
            val fetch = coroutineScope {
                launch { fetchTo(session.sourceUrl(playable), temporaryFile, playable.id) }.also { runningFetches[playable.id] = it }
            }
            if (discardedDownloads.remove(playable.id) || fetch.isCancelled) return@onMain
            SystemFileSystem.atomicMove(temporaryFile, file)

            if (owner == this.owner) addToLiveList(playable) else addToStoredList(owner, playable)
        } finally {
            runningFetches -= playable.id
            deleteFile(temporaryFile)
            downloadingState.update { it - playable.id }
            progressState.update { it - playable.id }
        }
    }

    fun remove(playable: Playable) {
        if (isDownloading(playable)) discardedDownloads += playable.id
        runningFetches[playable.id]?.cancel()
        owner?.let { deleteFile(it.fileFor(playable)) }
        setIds(liveList.ids - playable.id)
    }

    fun clear() {
        discardedDownloads += downloadingState.value
        runningFetches.values.forEach(Job::cancel)
        owner?.let { owner -> liveList.ids.forEach { id -> deleteFile(owner.fileFor(id)) } }
        setIds(emptyList())
    }

    /**
     * Moves the downloads the Flutter app filed under the email it had stored (which can differ in case or
     * spacing, or be missing after a QR login) to the email the server confirmed for the migrated session.
     */
    internal fun adoptFlutterDownloads() {
        val flutterEmail = preferences.flutterDownloadsEmail ?: return
        val host = preferences.host ?: return
        val email = preferences.userEmail ?: return
        preferences.flutterDownloadsEmail = null

        val flutterOwner = Owner.of(documents, host, flutterEmail)
        val owner = Owner.of(documents, host, email)
        if (flutterOwner == owner) return

        moveFiles(flutterOwner.directory, owner.directory)
        writeStoredPlayables(owner, (storedPlayables(owner) + storedPlayables(flutterOwner)).distinctBy(Playable::id))
        metadata[flutterOwner.metadataKey] = null
        load()
    }

    /** Forgets the list on logout; files stay on disk for the user's next login, as in the Flutter app. */
    internal fun reset() {
        owner = null
        setIds(emptyList())
    }

    private suspend fun fetchTo(url: String, file: Path, id: String) {
        api.http.prepareGet(url).execute { response ->
            if (!response.status.isSuccess()) throw HttpResponseException(response.status.value, response.bodyAsText())

            val size = response.contentLength()?.takeIf { it > 0 }
            var received = 0L
            val channel = response.bodyAsChannel()
            SystemFileSystem.sink(file).buffered().use { sink ->
                while (!channel.isClosedForRead) {
                    val chunk = channel.readBuffer(CHUNK_SIZE)
                    received += chunk.size
                    sink.transferFrom(chunk)
                    size?.let { reportProgress(id, received.toDouble() / it) }
                }
            }
        }
    }

    private fun reportProgress(id: String, fraction: Double) {
        val percent = (fraction.coerceIn(0.0, 1.0) * 100).toInt() / 100.0
        if (progressState.value[id] != percent) progressState.update { it + (id to percent) }
    }

    private fun addToLiveList(playable: Playable) {
        if (playableStore.byId(playable.id) == null) playableStore.sync(listOf(playable))
        setIds((liveList.ids + playable.id).distinct())
    }

    /** For a download that finished after its owner logged out. */
    private fun addToStoredList(owner: Owner, playable: Playable) {
        writeStoredPlayables(owner, storedPlayables(owner).filterNot { it.id == playable.id } + playable)
    }

    private fun storedPlayables(owner: Owner): List<Playable> = metadata[owner.metadataKey]?.let(::decodePlayables).orEmpty()

    private fun writeStoredPlayables(owner: Owner, playables: List<Playable>) {
        metadata[owner.metadataKey] = playables.takeIf { it.isNotEmpty() }?.let {
            KoelJson.encodeToJsonElement(ListSerializer(Playable.serializer()), it)
        }
    }

    private fun moveFiles(from: Path, to: Path) {
        if (!SystemFileSystem.exists(from)) return
        SystemFileSystem.createDirectories(to)
        SystemFileSystem.list(from).forEach { file ->
            val target = Path(to, file.name)
            if (!SystemFileSystem.exists(target)) runCatching { SystemFileSystem.atomicMove(file, target) }
        }
    }

    private fun setIds(ids: List<String>) {
        liveList.ids = ids
        downloadedIdsState.value = ids.toSet()
        persist()
    }

    private fun persist() {
        val owner = owner ?: return
        val items = liveList.items.value
        // The vault is cleared on logout, possibly before we are; never let that wipe the metadata.
        if (items.size != liveList.ids.size || persisted == owner to items) return
        persisted = owner to items
        writeStoredPlayables(owner, items)
    }

    private fun decodePlayables(json: JsonElement): List<Playable> =
        (json as? JsonArray).orEmpty().mapNotNull { item ->
            runCatching { KoelJson.decodeFromJsonElement(Playable.serializer(), item) }.getOrNull()
        }

    private fun deleteFile(file: Path) {
        runCatching { SystemFileSystem.delete(file, mustExist = false) }
    }

    /** Until the server confirms the email, downloads migrated from Flutter stay listed under the email Flutter used. */
    private fun currentOwner(): Owner? {
        val host = preferences.host ?: return null
        val email = preferences.userEmail ?: preferences.flutterDownloadsEmail ?: return null
        return Owner.of(documents, host, email)
    }

    private data class Owner(val metadataKey: String, val directory: Path) {
        companion object {
            fun of(documents: Path, host: String, email: String) = Owner(
                metadataKey = "$host.$email.songs",
                directory = Path(documents, sha256Hex("$host$email".lowercase())),
            )
        }

        fun fileFor(playable: Playable) = fileFor(playable.id)

        // The `.mp3` extension is kept from the Flutter app (whose player needed one on iOS)
        // so existing files are found regardless of their real format.
        fun fileFor(id: String) = Path(directory, "CACHE_$id.mp3")
    }

    internal companion object {
        const val CHUNK_SIZE = 64L * 1024

        fun sha256Hex(input: String): String =
            SHA256().digest(input.encodeToByteArray()).joinToString("") { byte ->
                (byte.toInt() and 0xff).toString(16).padStart(2, '0')
            }
    }
}
