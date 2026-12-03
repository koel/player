package phanan.koel.app

import android.provider.MediaStore
import org.junit.Assert.assertEquals
import org.junit.Test
import phanan.koel.app.audio.SpokenSearch
import phanan.koel.shared.player.MediaKind
import phanan.koel.shared.player.MediaRequest

class SpokenSearchTest {
    @Test
    fun anAlbumKeepsItsKindAndArtist() {
        val spoken = SpokenSearch(
            "abbey road by the beatles",
            focus = MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE,
            album = "Abbey Road",
            artist = "The Beatles",
        )

        assertEquals(MediaRequest(MediaKind.ALBUM, name = "Abbey Road", artist = "The Beatles"), spoken.request)
    }

    @Test
    fun anArtistFallsBackToTheWordsSaid() {
        val spoken = SpokenSearch("radiohead", focus = MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE)

        assertEquals(MediaRequest(MediaKind.ARTIST, name = "radiohead"), spoken.request)
    }

    @Test
    fun aSongKeepsItsTitleAndArtist() {
        val spoken = SpokenSearch("creep", focus = MediaStore.Audio.Media.ENTRY_CONTENT_TYPE, title = "Creep", artist = "Radiohead")

        assertEquals(MediaRequest(MediaKind.SONG, name = "Creep", artist = "Radiohead"), spoken.request)
    }

    @Test
    fun aPlaylistGenreAndRadioKeepTheirKinds() {
        assertEquals(MediaKind.PLAYLIST, SpokenSearch("road trip", focus = MediaStore.Audio.Playlists.ENTRY_CONTENT_TYPE).request.kind)
        assertEquals(MediaKind.GENRE, SpokenSearch("jazz", focus = MediaStore.Audio.Genres.ENTRY_CONTENT_TYPE).request.kind)
        assertEquals(MediaKind.RADIO_STATION, SpokenSearch("jazz fm", focus = "vnd.android.cursor.item/radio").request.kind)
    }

    @Test
    fun wordsWithoutAFocusAskForAnything() {
        assertEquals(MediaRequest(name = "weezer"), SpokenSearch("weezer").request)
    }

    @Test
    fun noWordsNameNothing() {
        assertEquals(MediaRequest(name = ""), SpokenSearch("").request)
    }
}
