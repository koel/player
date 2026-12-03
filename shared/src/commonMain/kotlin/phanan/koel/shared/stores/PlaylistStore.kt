package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.Playlist

class PlaylistStore internal constructor(
    private val api: ApiClient,
    private val playableStore: PlayableStore,
) : Resettable() {
    private val vault = Vault<Playlist> { it.id }
    private val list = vault.liveList()

    val playlists: StateFlow<List<Playlist>> = list.items

    /** Playlists whose songs can be added or removed by hand, i.e. not smart ones. */
    val standardPlaylists: StateFlow<List<Playlist>> = list.filtered { !it.isSmart }

    fun byId(id: String): Playlist? = vault[id]

    internal fun seed(playlists: List<Playlist>) {
        list.ids = vault.replaceAll(playlists).map(Playlist::id)
    }

    @Throws(Exception::class)
    suspend fun fetchAll() = onMain { seed(api.getList("playlists", Playlist.serializer())) }

    @Throws(Exception::class)
    suspend fun addToPlaylist(playables: List<Playable>, playlist: Playlist): Unit = onMain {
        requireStandard(playlist)
        api.post("playlists/${playlist.id}/songs", songsBody(playables))
        playableStore.addToPlaylistCollection(playlist.id, playables)
    }

    @Throws(Exception::class)
    suspend fun removeFromPlaylist(playables: List<Playable>, playlist: Playlist): Unit = onMain {
        requireStandard(playlist)
        api.delete("playlists/${playlist.id}/songs", songsBody(playables))
        playableStore.removeFromPlaylistCollection(playlist.id, playables)
    }

    @Throws(Exception::class)
    suspend fun addToFolder(playlist: Playlist, folderId: String): Unit = onMain {
        api.post("playlist-folders/$folderId/playlists", buildJsonObject {
            put("playlists", JsonArray(listOf(JsonPrimitive(playlist.id))))
        })
        vault.update(playlist.id) { it.copy(folderId = folderId) }
    }

    @Throws(Exception::class)
    suspend fun create(name: String, description: String? = null, folderId: String? = null): Playlist = onMain {
        val json = api.post("playlists", buildJsonObject {
            put("name", name)
            if (!description.isNullOrEmpty()) put("description", description)
            if (folderId != null) put("folder_id", folderId)
        })

        val playlist = vault.sync(KoelJson.decodeFromJsonElement(Playlist.serializer(), json))
        list.append(listOf(playlist.id))
        playlist
    }

    @Throws(Exception::class)
    suspend fun update(playlist: Playlist, name: String, description: String? = null, folderId: String? = null): Unit = onMain {
        api.put("playlists/${playlist.id}", buildJsonObject {
            put("name", name)
            put("description", description.orEmpty())
            put("folder_id", folderId)
            playlist.rules?.let { put("rules", it) }
        })
        vault.update(playlist.id) { it.copy(name = name, description = description, folderId = folderId) }
    }

    /** Removes the playlist right away, and puts it back if the server refuses. */
    @Throws(Exception::class)
    suspend fun remove(playlist: Playlist): Unit = onMain {
        list.removeOptimistically(playlist.id) { api.delete("playlists/${playlist.id}") }
        vault.remove(playlist.id)
        playableStore.forgetPlaylist(playlist.id)
    }

    override fun reset() {
        list.ids = emptyList()
        vault.clear()
    }

    private fun requireStandard(playlist: Playlist) =
        require(!playlist.isSmart) { "Smart playlists can't be changed by hand." }

    private fun songsBody(playables: List<Playable>) = buildJsonObject {
        put("songs", JsonArray(playables.map { JsonPrimitive(it.id) }))
    }
}
