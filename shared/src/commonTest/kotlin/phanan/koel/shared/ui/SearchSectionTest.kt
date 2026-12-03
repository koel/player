package phanan.koel.shared.ui

import phanan.koel.shared.models.Album
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.Podcast
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.stores.SearchResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchSectionTest {
    private val result = SearchResult(
        albums = listOf(Album(id = "1", name = "Album")),
        artists = listOf(Artist(id = "2", name = "Artist")),
        podcasts = listOf(Podcast(id = "3", title = "Podcast")),
        radioStations = listOf(RadioStation(id = "4", name = "Station", url = "https://radio.test")),
    )

    @Test
    fun showsSectionsWithResultsInFlutterOrder() {
        assertEquals(
            listOf(SearchSection.ALBUMS, SearchSection.ARTISTS, SearchSection.PODCASTS, SearchSection.RADIO_STATIONS),
            SearchSection.visible(result, supportsPodcasts = true, supportsRadioStations = true),
        )
    }

    @Test
    fun leavesOutPodcastsAndRadioTheServerLacks() {
        assertEquals(
            listOf(SearchSection.ALBUMS, SearchSection.ARTISTS),
            SearchSection.visible(result, supportsPodcasts = false, supportsRadioStations = false),
        )
        assertEquals(
            listOf(SearchSection.ALBUMS, SearchSection.ARTISTS, SearchSection.PODCASTS),
            SearchSection.visible(result, supportsPodcasts = true, supportsRadioStations = false),
        )
    }

    @Test
    fun showsNothingForAnEmptyResult() {
        assertTrue(SearchSection.visible(SearchResult(), supportsPodcasts = true, supportsRadioStations = true).isEmpty())
    }
}
