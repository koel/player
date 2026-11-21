package phanan.koel.shared.stores

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import phanan.koel.shared.models.Folder
import phanan.koel.shared.models.Song
import phanan.koel.shared.support.Fixtures
import phanan.koel.shared.support.Harness
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MediaBrowserStoreTest {
    private val h = Harness()
    private val playables = PlayableStore(h.api)
    private val store = MediaBrowserStore(h.api, playables)

    private fun folderJson(id: String, name: String, isUploads: Boolean = false) = buildJsonObject {
        put("type", "folders")
        put("id", id)
        put("parent_id", null)
        put("name", name)
        put("is_uploads", isUploads)
    }

    private fun songPage(vararg ids: String, nextCursor: String?) = buildJsonObject {
        put("data", JsonArray(ids.map { id -> JsonObject(Fixtures.song(id) + ("basename" to JsonPrimitive("$id.mp3"))) }))
        putJsonObject("meta") { put("next_cursor", nextCursor) }
    }.toString()

    @Test
    fun theTopOfTheLibraryListsItsFolders() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "browse/folders") {
            buildJsonObject {
                put("current", null)
                put("ancestors", buildJsonArray {})
                put("subfolders", buildJsonArray { add(folderJson("f1", "Jazz")); add(folderJson("f2", "Your uploads", isUploads = true)) })
            }.toString()
        }

        val folders = store.fetchSubfolders(folderId = null)

        assertEquals(listOf(Folder("f1", "Jazz"), Folder("f2", "Your uploads", isUploads = true)), folders)
        assertEquals("browse/folders", h.requests.single().path)
    }

    @Test
    fun aFoldersSongsComeAPageAtATime() = runTest(UnconfinedTestDispatcher()) {
        h.onRequest(HttpMethod.Get, "browse/songs") { request ->
            val isFirstPage = request.path.contains("cursor=&")
            Harness.Reply(200, if (isFirstPage) songPage("s1", "s2", nextCursor = "next=1") else songPage("s3", nextCursor = null))
        }

        val first = store.fetchSongPage(folderId = "f1")
        val second = store.fetchSongPage(folderId = "f1", cursor = first.nextCursor)

        assertEquals(listOf("s1", "s2"), first.items.map { it.id })
        assertEquals(listOf("s3.mp3"), second.items.map { (it as Song).basename })
        assertNull(second.nextCursor)
        assertEquals("browse/songs?cursor=next%3D1&folder=f1", h.requests.last().path)
        assertEquals("Song s3", playables.byId("s3")?.title)
    }

    @Test
    fun playingAFolderFetchesEverySongBelowIt() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Post, "songs/by-folders") { Fixtures.list(Fixtures.song("s1"), Fixtures.song("s2")) }

        val songs = store.fetchSongsUnder(Folder("f1", "Jazz"))

        assertEquals(listOf("s1", "s2"), songs.map { it.id })
        assertEquals(JsonArray(listOf(JsonPrimitive("f1"))), h.requests.single().body.jsonObject["folders"])
    }
}
