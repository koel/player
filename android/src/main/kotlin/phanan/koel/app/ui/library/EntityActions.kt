package phanan.koel.app.ui.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MicExternalOn
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import phanan.koel.app.AppModel
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.models.Album
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.Folder
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.Podcast
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.player.PlaybackState
import phanan.koel.shared.session.Feature

/** What the menus and swipes do with albums, artists, playlists, podcasts and stations, with iOS's toasts. */
class EntityActions(private val app: AppModel) {
    private val scope = MainScope()
    private val player get() = app.core.player

    val supportsFavorites: Boolean get() = app.core.session.supports(Feature.FAVORITE_ENTITIES)

    private fun attempt(failureMessage: String? = null, action: suspend () -> Unit) {
        scope.launch { runCatching { action() }.onFailure { app.messages.showError(message = failureMessage) } }
    }

    /** Fetches a collection's songs, then plays or queues them the way the song menus do. */
    private fun withSongs(fetch: suspend () -> List<Playable>, action: (List<Playable>) -> Unit) = attempt {
        val songs = fetch()
        if (songs.isNotEmpty()) action(songs)
    }

    /** Play, Shuffle, Play Next and Play Last: on [playables] a screen already shows, or else on what [fetch] gets when one is picked. */
    private fun queueMenu(playables: List<Playable>?, fetch: suspend () -> List<Playable>, startsSection: Boolean): List<MenuAction> {
        val isEnabled = playables == null || playables.isNotEmpty()
        fun withQueued(action: (List<Playable>) -> Unit) = if (playables == null) withSongs(fetch, action) else action(playables)
        return listOf(
            MenuAction("Play", Icons.Default.PlayArrow, isEnabled = isEnabled, startsSection = startsSection) { withQueued { app.actions.play(it) } },
            MenuAction("Shuffle", Icons.Default.Shuffle, isEnabled = isEnabled) { withQueued { app.actions.play(it, shuffled = true) } },
            MenuAction("Play Next", Icons.AutoMirrored.Filled.PlaylistPlay, isEnabled = isEnabled) { withQueued { app.actions.playNext(it) } },
            MenuAction("Play Last", Icons.AutoMirrored.Filled.QueueMusic, isEnabled = isEnabled) { withQueued { app.actions.playLast(it) } },
        )
    }

    private val offersFavorites get() = supportsFavorites && app.serverActions.offersLibraryChanges

    private fun favoriteAction(isFavorite: Boolean, toggle: suspend () -> Unit) =
        MenuAction(if (isFavorite) "Undo Favorite" else "Favorite", if (isFavorite) Icons.Default.HeartBroken else Icons.Default.FavoriteBorder) {
            attempt { toggle() }
        }

    fun albumSongs(album: Album): suspend () -> List<Playable> = { app.core.playables.fetchForAlbum(album.id) }

    fun artistSongs(artist: Artist): suspend () -> List<Playable> = { app.core.playables.fetchForArtist(artist.id) }

    fun playLast(artist: Artist) = withSongs(artistSongs(artist)) { app.actions.playLast(it) }

    fun playLast(album: Album) = withSongs(albumSongs(album)) { app.actions.playLast(it) }

    /** [playables] are the album's songs when the screen has them; otherwise the queue actions fetch them. */
    fun albumMenu(album: Album, onEdit: (() -> Unit)?, playables: List<Playable>? = null): List<MenuAction> = buildList {
        if (offersFavorites) add(favoriteAction(album.favorite) { app.core.albums.toggleFavorite(album) })
        addAll(queueMenu(playables, albumSongs(album), startsSection = isNotEmpty()))
        val canGoToArtist = app.serverActions.offersGoToArtist(album)
        if (canGoToArtist) {
            add(MenuAction("Go to Artist", Icons.Outlined.MicExternalOn, startsSection = true) { app.navigator.push(Route.Artist(album.artistId)) })
        }
        if (onEdit != null && app.serverActions.offersEdit(album)) {
            add(MenuAction("Edit…", Icons.Default.Edit, startsSection = !canGoToArtist, opensFollowUp = true, onClick = onEdit))
        }
    }

    /** [playables] are the artist's songs when the screen has them; otherwise the queue actions fetch them. */
    fun artistMenu(artist: Artist, onInfo: () -> Unit, onEdit: (() -> Unit)?, playables: List<Playable>? = null): List<MenuAction> = buildList {
        if (offersFavorites) add(favoriteAction(artist.favorite) { app.core.artists.toggleFavorite(artist) })
        if (app.serverActions.offersServerLookups) add(MenuAction("Info", Icons.Outlined.Info, opensFollowUp = true, onClick = onInfo))
        addAll(queueMenu(playables, artistSongs(artist), startsSection = true))
        if (onEdit != null && app.serverActions.offersEdit(artist)) add(MenuAction("Edit…", Icons.Default.Edit, startsSection = true, opensFollowUp = true, onClick = onEdit))
    }

    /** Every song in [folder] and the folders below it. */
    fun folderMenu(folder: Folder): List<MenuAction> =
        queueMenu(playables = null, fetch = { app.core.mediaBrowser.fetchSongsUnder(folder) }, startsSection = false)

    /** Queues every song of [playlists] at the end, as the Flutter swipe did. */
    fun queue(playlists: List<Playlist>) = attempt {
        val songs = playlists.flatMap { runCatching { app.core.playables.fetchForPlaylist(it.id) }.getOrDefault(emptyList()) }
        if (songs.isEmpty()) app.messages.show("No songs found.", icon = Icons.Default.RemoveCircleOutline) else app.actions.playLast(songs)
    }

    fun delete(playlist: Playlist) = attempt("Could not delete playlist.") {
        app.core.playlists.remove(playlist)
        app.messages.show("Playlist deleted", icon = Icons.Default.Delete)
    }

    fun move(playlist: Playlist, folderId: String?) = attempt("Could not update playlist.") {
        app.core.playlists.update(playlist, playlist.name, playlist.description, folderId)
        app.messages.show("Playlist updated")
    }

    /** [playables] are the playlist's songs when the screen has them; otherwise Play Last fetches them. */
    fun playlistMenu(playlist: Playlist, onEdit: () -> Unit, onMove: () -> Unit, onDelete: () -> Unit, playables: List<Playable>? = null): List<MenuAction> = buildList {
        add(
            MenuAction("Play Last", Icons.AutoMirrored.Filled.QueueMusic, isEnabled = playables?.isNotEmpty() ?: true) {
                if (playables == null) queue(listOf(playlist)) else app.actions.playLast(playables)
            },
        )
        if (app.serverActions.offersEdit(playlist)) {
            add(MenuAction("Edit…", Icons.Default.Edit, startsSection = true, opensFollowUp = true, onClick = onEdit))
            if (app.core.playlistFolders.folders.value.isNotEmpty()) add(MenuAction("Move to Folder", Icons.Default.Folder, opensFollowUp = true, onClick = onMove))
        }
        if (app.serverActions.offersDelete(playlist)) add(MenuAction("Delete", Icons.Default.Delete, isDestructive = true, startsSection = true, opensFollowUp = true, onClick = onDelete))
    }

    /** Picks up the episode in progress if there is one, otherwise plays from the top. [episodes] skips fetching them. */
    fun play(podcast: Podcast, shuffled: Boolean = false, episodes: List<Playable>? = null) = attempt {
        val all = episodes ?: app.core.playables.fetchForPodcast(podcast.id)
        if (all.isEmpty()) return@attempt
        val current = all.firstOrNull { it.id == podcast.state.currentEpisodeId }
        if (!shuffled && current != null) app.actions.playFrom(current, all) else app.actions.play(all, shuffled)
    }

    suspend fun checkForNewEpisodes(podcast: Podcast) {
        runCatching { app.core.playables.fetchForPodcast(podcast.id, checkForNewEpisodes = true) }
            .onSuccess { app.messages.show("Feed refreshed", icon = Icons.Default.Refresh) }
            .onFailure { app.messages.showError("Refresh failed") }
    }

    fun unsubscribe(podcast: Podcast) = attempt("Could not unsubscribe.") {
        app.core.podcasts.unsubscribe(podcast)
        app.messages.show("Unsubscribed", icon = Icons.Default.RemoveCircleOutline)
    }

    /** [episodes] are the podcast's episodes when the screen has them; otherwise playing fetches them. */
    fun podcastMenu(podcast: Podcast, onUnsubscribe: () -> Unit, episodes: List<Playable>? = null): List<MenuAction> = buildList {
        val canPlay = episodes?.isNotEmpty() ?: true
        add(MenuAction(if (podcast.state.currentEpisodeId == null) "Play All" else "Continue", Icons.Default.PlayArrow, isEnabled = canPlay) { play(podcast, episodes = episodes) })
        add(MenuAction("Shuffle", Icons.Default.Shuffle, isEnabled = canPlay) { play(podcast, shuffled = true, episodes = episodes) })
        if (offersFavorites) add(favoriteAction(podcast.favorite) { app.core.podcasts.toggleFavorite(podcast) }.withSectionStart())
        if (app.serverActions.offersServerLookups) {
            add(MenuAction("Refresh", Icons.Default.Refresh, startsSection = !offersFavorites) { scope.launch { checkForNewEpisodes(podcast) } })
        }
        if (app.serverActions.offersLibraryChanges) {
            add(MenuAction("Unsubscribe", Icons.Default.RemoveCircleOutline, isDestructive = true, startsSection = true, opensFollowUp = true, onClick = onUnsubscribe))
        }
    }

    fun isCurrent(station: RadioStation, state: PlaybackState = player.state.value) = state.radioStation?.id == station.id

    fun isLive(station: RadioStation, state: PlaybackState = player.state.value) = isCurrent(station, state) && (state.isPlaying || state.isBuffering)

    fun play(station: RadioStation) = attempt("Could not play station.") { player.playRadio(station) }

    fun delete(station: RadioStation) = attempt("Could not delete station.") {
        app.core.radioStations.remove(station)
        app.messages.show("Station deleted", icon = Icons.Default.Delete)
    }

    fun stationMenu(station: RadioStation, onEdit: () -> Unit, onDelete: () -> Unit): List<MenuAction> = buildList {
        if (isLive(station)) {
            add(MenuAction("Stop", Icons.Default.Stop) { player.stopRadio() })
        } else {
            add(MenuAction("Play", Icons.Default.PlayArrow) { play(station) })
        }
        if (offersFavorites) add(favoriteAction(station.favorite) { app.core.radioStations.toggleFavorite(station) })
        val canEdit = app.serverActions.offersEdit(station)
        if (canEdit) add(MenuAction("Edit…", Icons.Default.Edit, startsSection = true, opensFollowUp = true, onClick = onEdit))
        if (app.serverActions.offersDelete(station)) add(MenuAction("Delete", Icons.Default.Delete, isDestructive = true, startsSection = !canEdit, opensFollowUp = true, onClick = onDelete))
    }
}

private fun MenuAction.withSectionStart() = MenuAction(label, icon, isDestructive, isEnabled, startsSection = true, opensFollowUp = opensFollowUp, onClick = onClick)
