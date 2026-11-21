package phanan.koel.shared.stores

import io.ktor.http.encodeURLParameter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.putJsonArray
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.api.CursorPage
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.models.Folder
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.PlayableListSerializer
import phanan.koel.shared.onMain

/** The server's folders and their songs. A null folder is the top of the library. */
class MediaBrowserStore internal constructor(private val api: ApiClient, private val playables: PlayableStore) {
    @Throws(Exception::class)
    suspend fun fetchSubfolders(folderId: String?): List<Folder> = onMain {
        val view = api.get("browse/folders${folderId?.let { "?folder=$it" }.orEmpty()}").jsonObject
        KoelJson.decodeFromJsonElement(ListSerializer(Folder.serializer()), view.getValue("subfolders"))
    }

    /** The songs right in the folder, not in the ones below it. A null [cursor] asks for the first page. */
    @Throws(Exception::class)
    suspend fun fetchSongPage(folderId: String?, cursor: String? = null): CursorPage<Playable> = onMain {
        val folderQuery = folderId?.let { "&folder=$it" }.orEmpty()
        val page = api.getCursorPage("browse/songs?cursor=${cursor.orEmpty().encodeURLParameter()}$folderQuery", PlayableListSerializer)
        page.copy(items = playables.sync(page.items))
    }

    /** Every song in [folder] and the folders below it. */
    @Throws(Exception::class)
    suspend fun fetchSongsUnder(folder: Folder): List<Playable> = onMain {
        playables.sync(api.post("songs/by-folders", buildJsonObject { putJsonArray("folders") { add(folder.id) } }))
    }
}
