package phanan.koel.shared.stores

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import phanan.koel.shared.models.MoodMix
import phanan.koel.shared.support.Fixtures
import phanan.koel.shared.support.Harness
import kotlin.test.Test
import kotlin.test.assertEquals

class MoodMixStoreTest {
    private val h = Harness()
    private val playables = PlayableStore(h.api)
    private val store = MoodMixStore(h.api, playables)

    @Test
    fun aMixFetchesItsSongsBySlug() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "mood-mixes/feel-good") { Fixtures.list(Fixtures.song("s1"), Fixtures.song("s2")) }

        val songs = store.fetchSongs(MoodMix.FEEL_GOOD)

        assertEquals(listOf("s1", "s2"), songs.map { it.id })
        assertEquals("Song s1", playables.byId("s1")?.title)
    }
}
