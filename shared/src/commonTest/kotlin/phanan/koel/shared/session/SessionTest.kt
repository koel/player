package phanan.koel.shared.session

import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.Song
import phanan.koel.shared.support.Harness
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionTest {
    private val h = Harness()

    @Test
    fun songsAndEpisodesStreamUntranscodedFromTheCdn() {
        h.session.update(ServerInfo(SemanticVersion(7, 0, 0), cdnUrl = "https://cdn.koel.test", useLastFm = false, songCount = 0))
        val token = h.preferences.audioToken.orEmpty()

        assertEquals("https://cdn.koel.test/play/s1?t=$token", h.session.sourceUrl(Song(id = "s1", title = "Song")))
        assertEquals("https://cdn.koel.test/play/e1?t=$token", h.session.sourceUrl(Episode(id = "e1", title = "Episode")))
    }

    @Test
    fun theLosslessFormatsTheDevicePlaysAskTheServerNotToConvertThem() {
        val session = Session(h.preferences, listOf(LosslessFormat.FLAC, LosslessFormat.WAV))
        session.update(ServerInfo(SemanticVersion(7, 0, 0), cdnUrl = "https://cdn.koel.test", useLastFm = false, songCount = 0))
        val token = h.preferences.audioToken.orEmpty()

        assertEquals("https://cdn.koel.test/play/s1?t=$token&lossless[]=flac&lossless[]=wav", session.sourceUrl(Song(id = "s1", title = "Song")))
    }
}
