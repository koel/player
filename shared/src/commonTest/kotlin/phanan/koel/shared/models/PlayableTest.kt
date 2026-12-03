package phanan.koel.shared.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayableTest {
    @Test
    fun aSongLeadsToItsAlbumAndArtist() {
        val song = Song(id = "s1", title = "Song", albumId = "al1", artistId = "ar1")

        assertEquals(PlayableLink.Album("al1"), song.albumLink)
        assertEquals(PlayableLink.Artist("ar1"), song.creatorLink)
    }

    @Test
    fun anEpisodeLeadsToItsPodcastOnly() {
        val episode = Episode(id = "e1", title = "Episode", podcastId = "p1")

        assertNull(episode.albumLink)
        assertEquals(PlayableLink.Podcast("p1"), episode.creatorLink)
    }
}
