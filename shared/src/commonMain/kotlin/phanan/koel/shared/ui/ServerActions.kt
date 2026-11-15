package phanan.koel.shared.ui

import phanan.koel.shared.models.Album
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.RadioStation

/** Which server-backed actions the menus and swipes offer. Offline, they are hidden rather than left to fail. */
class ServerActions(private val isOffline: Boolean) {
    /** Favorites, adding to a playlist, renaming or deleting a playlist folder, unsubscribing from a podcast. */
    val offersLibraryChanges: Boolean get() = !isOffline

    /** Info, Refresh, Download and Go to…, which need the server to answer. */
    val offersServerLookups: Boolean get() = !isOffline

    fun offersEdit(album: Album): Boolean = album.canEdit && !isOffline

    fun offersEdit(artist: Artist): Boolean = artist.canEdit && !isOffline

    /** Covers Move to Folder and removing songs too, which edit the playlist as well. */
    fun offersEdit(playlist: Playlist): Boolean = playlist.canEdit && !isOffline

    fun offersEdit(station: RadioStation): Boolean = station.canEdit && !isOffline

    fun offersDelete(playlist: Playlist): Boolean = playlist.canDelete && !isOffline

    fun offersDelete(station: RadioStation): Boolean = station.canDelete && !isOffline

    fun offersGoToArtist(album: Album): Boolean = album.hasBrowsableArtist && !isOffline
}
