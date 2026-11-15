package phanan.koel.shared.ui

import phanan.koel.shared.models.Album
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.Permissions
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.RadioStation
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerActionsTest {
    private val allowed = Permissions(edit = true, delete = true)
    private val album = Album("album-1", "Album", artistName = "Artist", permissions = allowed)
    private val artist = Artist("artist-1", "Artist", permissions = allowed)
    private val playlist = Playlist("playlist-1", "Playlist", permissions = allowed)
    private val station = RadioStation("station-1", "Station", "https://radio.test", permissions = allowed)

    @Test
    fun onlineOffersWhatThePermissionsAllow() {
        val actions = ServerActions(isOffline = false)

        assertTrue(actions.offersEdit(album))
        assertTrue(actions.offersEdit(artist))
        assertTrue(actions.offersEdit(playlist))
        assertTrue(actions.offersEdit(station))
        assertTrue(actions.offersDelete(playlist))
        assertTrue(actions.offersDelete(station))
        assertTrue(actions.offersGoToArtist(album))
        assertTrue(actions.offersLibraryChanges)
        assertTrue(actions.offersServerLookups)
    }

    @Test
    fun onlineStillRespectsThePermissions() {
        val actions = ServerActions(isOffline = false)

        assertFalse(actions.offersEdit(album.copy(permissions = Permissions())))
        assertFalse(actions.offersDelete(playlist.copy(permissions = Permissions(edit = true))))
        assertFalse(actions.offersGoToArtist(album.copy(artistName = "Various Artists")))
    }

    @Test
    fun offlineHidesEverythingThatNeedsTheServer() {
        val actions = ServerActions(isOffline = true)

        assertFalse(actions.offersEdit(album))
        assertFalse(actions.offersEdit(artist))
        assertFalse(actions.offersEdit(playlist))
        assertFalse(actions.offersEdit(station))
        assertFalse(actions.offersDelete(playlist))
        assertFalse(actions.offersDelete(station))
        assertFalse(actions.offersGoToArtist(album))
        assertFalse(actions.offersLibraryChanges)
        assertFalse(actions.offersServerLookups)
    }
}
