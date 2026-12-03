package phanan.koel.shared.player

import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.onMain
import phanan.koel.shared.stores.FavoriteStore
import phanan.koel.shared.stores.GenreStore
import phanan.koel.shared.stores.PlayableStore
import phanan.koel.shared.stores.PlaylistStore
import phanan.koel.shared.stores.PodcastStore
import phanan.koel.shared.stores.RadioStationStore
import phanan.koel.shared.stores.RecentlyPlayedStore
import phanan.koel.shared.stores.SearchStore

enum class MediaKind { ANY, SONG, ALBUM, ARTIST, PLAYLIST, GENRE, RADIO_STATION, PODCAST }

/** What Siri or Google Assistant heard, like "play the album Abbey Road" or "play Radiohead". */
data class MediaRequest(
    val kind: MediaKind = MediaKind.ANY,
    val name: String? = null,
    val artist: String? = null,
    val genre: String? = null,
    val shuffle: Boolean = false,
)

sealed interface MediaMatch {
    data class Playables(val playables: List<Playable>, val shuffle: Boolean) : MediaMatch
    data class Station(val station: RadioStation) : MediaMatch
}

/**
 * Turns a spoken request into something to play. A request naming nothing resumes the queue, or shuffles the library
 * when nothing is queued. Without a kind, an exact name match wins in the order playlist, artist, album, genre, radio
 * station, podcast, song; with none, the top search result does.
 */
class MediaRequests internal constructor(
    private val search: SearchStore,
    private val playables: PlayableStore,
    private val playlists: PlaylistStore,
    private val genres: GenreStore,
    private val favorites: FavoriteStore,
    private val recentlyPlayed: RecentlyPlayedStore,
    private val radioStations: RadioStationStore,
    private val podcasts: PodcastStore,
    private val player: PlayerController,
) {
    /** False when nothing matched. */
    @Throws(Exception::class)
    suspend fun play(request: MediaRequest): Boolean = onMain {
        if (request.namesNothing && player.hasSomethingToResume) {
            player.play()
            return@onMain true
        }
        when (val match = resolve(request)) {
            is MediaMatch.Playables -> player.replaceQueue(match.playables, shuffle = match.shuffle, autoPlay = true)
            is MediaMatch.Station -> player.playRadio(match.station)
            null -> return@onMain false
        }
        true
    }

    @Throws(Exception::class)
    suspend fun resolve(spoken: MediaRequest): MediaMatch? = onMain {
        val request = spoken.onlyArtistAsArtist()
        val name = request.name?.trim().orEmpty()
        val genre = request.genre?.trim().orEmpty()
        val match = when {
            name.isEmpty() && genre.isNotEmpty() -> genre(genre)
            name.isEmpty() -> MediaMatch.Playables(playables.fetchRandom(), shuffle = true)
            else -> when (request.kind) {
                MediaKind.SONG -> song(name, request.artist)
                MediaKind.ALBUM -> album(name, request.artist)
                MediaKind.ARTIST -> artist(name)
                MediaKind.PLAYLIST -> playlist(name)
                MediaKind.GENRE -> genre(name)
                MediaKind.RADIO_STATION -> station(name)
                MediaKind.PODCAST -> podcast(name) ?: episode(name)
                MediaKind.ANY -> anything(name, request.artist)
            }
        }
        when (match) {
            is MediaMatch.Playables -> match.takeIf { it.playables.isNotEmpty() }?.let { if (request.shuffle) it.copy(shuffle = true) else it }
            else -> match
        }
    }

    private val PlayerController.hasSomethingToResume get() = state.value.let { it.queue.isNotEmpty() || it.isRadioMode }

    private val MediaRequest.namesNothing get() = name.isNullOrBlank() && artist.isNullOrBlank() && genre.isNullOrBlank()

    /** "Play songs by Radiohead" names only the artist. */
    private fun MediaRequest.onlyArtistAsArtist() =
        if (name.isNullOrBlank() && !artist.isNullOrBlank()) copy(kind = MediaKind.ARTIST, name = artist, artist = null) else this

    private suspend fun anything(name: String, artist: String?): MediaMatch? {
        playlist(name, exactOnly = true)?.let { return it }
        val excerpts = search.searchExcerpts(name)
        excerpts.artists.firstOrNull { it.name.matches(name) }?.let { return artistSongs(it.id) }
        excerpts.albums.byArtist(artist) { it.artistName }.firstOrNull { it.name.matches(name) }?.let { return albumSongs(it.id) }
        genre(name, exactOnly = true)?.let { return it }
        station(name, exactOnly = true)?.let { return it }
        podcast(name, exactOnly = true)?.let { return it }
        song(name, artist, exactOnly = true)?.let { return it }
        excerpts.playables.byArtist(artist) { it.subtitle }.firstOrNull()?.let { return MediaMatch.Playables(listOf(it), shuffle = false) }
        excerpts.albums.firstOrNull()?.let { return albumSongs(it.id) }
        return excerpts.artists.firstOrNull()?.let { artistSongs(it.id) }
    }

    private suspend fun song(name: String, artist: String?, exactOnly: Boolean = false): MediaMatch? {
        val found = search.searchPlayables(name).byArtist(artist) { it.subtitle }
        val song = found.firstOrNull { it.title.matches(name) } ?: found.firstOrNull()?.takeUnless { exactOnly }
        return song?.let { MediaMatch.Playables(listOf(it), shuffle = false) }
    }

    private suspend fun album(name: String, artist: String?): MediaMatch? {
        val found = search.searchExcerpts(name).albums.byArtist(artist) { it.artistName }
        return (found.firstOrNull { it.name.matches(name) } ?: found.firstOrNull())?.let { albumSongs(it.id) }
    }

    private suspend fun artist(name: String): MediaMatch? {
        val found = search.searchExcerpts(name).artists
        return (found.firstOrNull { it.name.matches(name) } ?: found.firstOrNull())?.let { artistSongs(it.id) }
    }

    private suspend fun playlist(name: String, exactOnly: Boolean = false): MediaMatch? {
        val spokenName = name.removePrefix("my ").removePrefix("My ")
        if (FAVORITES_NAMES.any { it.matches(spokenName) }) return MediaMatch.Playables(favorites.fetch(), shuffle = false)
        if (RECENTLY_PLAYED_NAMES.any { it.matches(spokenName) }) return MediaMatch.Playables(recentlyPlayed.fetch(), shuffle = false)

        playlists.fetchAll()
        val all = playlists.playlists.value
        val playlist = all.firstOrNull { it.name.matches(name) } ?: all.named(spokenName, exactOnly) { it.name }
        return playlist?.let { MediaMatch.Playables(playables.fetchForPlaylist(it.id), shuffle = false) }
    }

    private suspend fun genre(name: String, exactOnly: Boolean = false): MediaMatch? {
        val genre = genres.fetch().named(name, exactOnly) { it.name }
        return genre?.let { MediaMatch.Playables(playables.fetchRandomForGenre(it.id), shuffle = false) }
    }

    private suspend fun station(name: String, exactOnly: Boolean = false): MediaMatch? {
        radioStations.fetchAll()
        return radioStations.stations.value.named(name, exactOnly) { it.name }?.let { MediaMatch.Station(it) }
    }

    /** Newest episode first, as in "play the latest episode of …". */
    private suspend fun podcast(name: String, exactOnly: Boolean = false): MediaMatch? {
        podcasts.fetchAll()
        val podcast = podcasts.podcasts.value.named(name, exactOnly) { it.title } ?: return null
        val episodes = playables.fetchForPodcast(podcast.id, forceRefresh = true).sortedByDescending { it.createdAt }
        return MediaMatch.Playables(episodes, shuffle = false)
    }

    private suspend fun episode(name: String): MediaMatch? {
        val found = search.searchPlayables(name).filterIsInstance<Episode>()
        return (found.firstOrNull { it.title.matches(name) } ?: found.firstOrNull())?.let { MediaMatch.Playables(listOf(it), shuffle = false) }
    }

    private suspend fun albumSongs(albumId: String) = MediaMatch.Playables(playables.fetchForAlbum(albumId), shuffle = false)

    private suspend fun artistSongs(artistId: String) = MediaMatch.Playables(playables.fetchForArtist(artistId), shuffle = true)

    private fun <T> List<T>.named(name: String, exactOnly: Boolean, nameOf: (T) -> String): T? =
        firstOrNull { nameOf(it).matches(name) } ?: firstOrNull { nameOf(it).contains(name, ignoreCase = true) }.takeUnless { exactOnly }

    /** Keeps the items by [artist] when there are any, so a misheard artist still finds the name. */
    private fun <T> List<T>.byArtist(artist: String?, artistOf: (T) -> String): List<T> {
        if (artist.isNullOrBlank()) return this
        return filter { artistOf(it).matches(artist) }.ifEmpty { this }
    }

    private fun String.matches(spoken: String) = trim().equals(spoken.trim(), ignoreCase = true)

    private companion object {
        val FAVORITES_NAMES = listOf("favorites", "favourites", "favorite songs", "favourite songs", "liked songs", "loved songs")
        val RECENTLY_PLAYED_NAMES = listOf("recently played", "recently played songs", "recent songs", "recent music")
    }
}
