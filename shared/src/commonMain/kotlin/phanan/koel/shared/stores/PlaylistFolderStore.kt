package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.models.PlaylistFolder

class PlaylistFolderStore internal constructor(private val api: ApiClient) : Resettable() {
    private val vault = Vault<PlaylistFolder> { it.id }
    private val list = vault.liveList()

    val folders: StateFlow<List<PlaylistFolder>> = list.items

    fun byId(id: String): PlaylistFolder? = vault[id]

    internal fun seed(folders: List<PlaylistFolder>) {
        list.ids = vault.replaceAll(folders).map(PlaylistFolder::id)
    }

    @Throws(Exception::class)
    suspend fun fetchAll(): Unit = onMain {
        seed(api.getList("playlist-folders", PlaylistFolder.serializer()))
    }

    @Throws(Exception::class)
    suspend fun create(name: String): PlaylistFolder = onMain {
        val json = api.post("playlist-folders", buildJsonObject { put("name", name) })
        val folder = vault.sync(KoelJson.decodeFromJsonElement(PlaylistFolder.serializer(), json))
        list.append(listOf(folder.id))
        folder
    }

    @Throws(Exception::class)
    suspend fun rename(folder: PlaylistFolder, name: String): Unit = onMain {
        api.patch("playlist-folders/${folder.id}", buildJsonObject { put("name", name) })
        vault.update(folder.id) { it.copy(name = name) }
    }

    /** Removes the folder right away, and puts it back if the server refuses. */
    @Throws(Exception::class)
    suspend fun remove(folder: PlaylistFolder): Unit = onMain {
        list.removeOptimistically(folder.id) { api.delete("playlist-folders/${folder.id}") }
        vault.remove(folder.id)
    }

    override fun reset() {
        list.ids = emptyList()
        vault.clear()
    }
}
