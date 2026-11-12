package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.jsonObject
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.array
import phanan.koel.shared.json.decodeList
import phanan.koel.shared.models.Album
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.Podcast
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.storage.Preferences

data class SearchResult(
    val playables: List<Playable> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList(),
    val podcasts: List<Podcast> = emptyList(),
    val radioStations: List<RadioStation> = emptyList(),
)

class SearchStore internal constructor(
    private val api: ApiClient,
    private val playableStore: PlayableStore,
    private val albumStore: AlbumStore,
    private val artistStore: ArtistStore,
    private val podcastStore: PodcastStore,
    private val radioStationStore: RadioStationStore,
    private val preferences: Preferences,
) : Resettable() {
    private val excerptCache = mutableMapOf<String, SearchResult>()
    private val playableCache = mutableMapOf<String, List<Playable>>()

    private val recentSearchesState = MutableStateFlow(preferences.recentSearches)

    /** Newest first. */
    val recentSearches: StateFlow<List<String>> = recentSearchesState.asStateFlow()

    fun rememberSearch(keywords: String) {
        val trimmed = keywords.trim()
        if (trimmed.isEmpty()) return
        updateRecentSearches { searches ->
            (listOf(trimmed) + searches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(MAX_RECENT_SEARCHES)
        }
    }

    fun forgetSearch(keywords: String) = updateRecentSearches { searches -> searches - keywords }

    fun clearRecentSearches() = updateRecentSearches { emptyList() }

    private fun updateRecentSearches(change: (List<String>) -> List<String>) {
        recentSearchesState.value = change(recentSearchesState.value)
        preferences.recentSearches = recentSearchesState.value
    }

    @Throws(Exception::class)
    suspend fun searchExcerpts(keywords: String): SearchResult = onMain {
        excerptCache[keywords]?.let { return@onMain it.withCurrentEntities() }

        val response = api.get("search?q=${keywords.encodeURLParameter()}").jsonObject
        val result = SearchResult(
            playables = playableStore.sync(response.array("songs")),
            artists = artistStore.sync(response.decodeList("artists", Artist.serializer())),
            albums = albumStore.sync(response.decodeList("albums", Album.serializer())),
            podcasts = podcastStore.sync(response.decodeList("podcasts", Podcast.serializer())),
            radioStations = radioStationStore.sync(response.decodeList("radio_stations", RadioStation.serializer())),
        )

        excerptCache[keywords] = result
        result
    }

    @Throws(Exception::class)
    suspend fun searchPlayables(keywords: String): List<Playable> = onMain {
        playableCache[keywords]?.let { cached -> return@onMain cached.map { playableStore.byId(it.id) ?: it } }

        val result = playableStore.sync(api.get("search/songs?q=${keywords.encodeURLParameter()}"))
        playableCache[keywords] = result
        result
    }

    override fun reset() {
        excerptCache.clear()
        playableCache.clear()
        clearRecentSearches()
    }

    private fun SearchResult.withCurrentEntities() = copy(
        playables = playables.map { playableStore.byId(it.id) ?: it },
        artists = artists.map { artistStore.byId(it.id) ?: it },
        albums = albums.map { albumStore.byId(it.id) ?: it },
        podcasts = podcasts.map { podcastStore.byId(it.id) ?: it },
        radioStations = radioStations.map { radioStationStore.byId(it.id) ?: it },
    )
}

private const val MAX_RECENT_SEARCHES = 20
