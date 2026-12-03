package phanan.koel.shared.player

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EpisodeResumeTest {
    private val serverProgress = CompletableDeferred<Double>()
    private val lookedUp = mutableListOf<String>()
    private var isOffline = false
    private var playCount = 0

    private fun TestScope.resume() = EpisodeResume(
        backgroundScope,
        episodeProgress = { episode -> lookedUp += episode.id; serverProgress.await() },
        isOffline = { isOffline },
    )

    private val episode = Episode(id = "e1", title = "Episode")
    private val song = Song(id = "s1", title = "Song")

    @Test
    fun looksUpAnEpisodeBeforeItsFirstPlay() = runTest(UnconfinedTestDispatcher()) {
        val resume = resume()

        resume.whenPositionKnown(episode) { playCount++ }
        assertTrue(resume.isLookingUp)
        assertEquals(0, playCount)

        serverProgress.complete(120.0)
        assertEquals(1, playCount)
        assertEquals(120.0, resume["e1"])
    }

    @Test
    fun playsRightAwayWhenThereIsNothingToLookUp() = runTest(UnconfinedTestDispatcher()) {
        val resume = resume()
        resume.remember("e1", 30.0)

        resume.whenPositionKnown(song) { playCount++ }
        resume.whenPositionKnown(episode) { playCount++ }
        isOffline = true
        resume.whenPositionKnown(Episode(id = "e2", title = "Other")) { playCount++ }

        assertEquals(3, playCount)
        assertEquals(emptyList(), lookedUp)
    }

    @Test
    fun aCancelledLookupNeverPlays() = runTest(UnconfinedTestDispatcher()) {
        val resume = resume()

        resume.whenPositionKnown(episode) { playCount++ }
        resume.cancelLookup()
        serverProgress.complete(120.0)

        assertFalse(resume.isLookingUp)
        assertEquals(0, playCount)
    }

    @Test
    fun remembersProgressOnlyForWhatResumes() = runTest(UnconfinedTestDispatcher()) {
        val resume = resume()

        resume.rememberProgress(song, 10)
        resume.rememberProgress(episode, 10)

        assertNull(resume["s1"])
        assertEquals(10.0, resume["e1"])
    }

    @Test
    fun anEpisodePlayedThroughStartsOver() = runTest(UnconfinedTestDispatcher()) {
        val resume = resume()
        resume.remember("e1", 990.0)

        resume.rememberPlayedThrough("e1")
        resume.rememberPlayedThrough("s1")

        assertEquals(0.0, resume["e1"])
        assertNull(resume["s1"])
    }
}
