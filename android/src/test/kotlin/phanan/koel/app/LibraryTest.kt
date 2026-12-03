package phanan.koel.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import phanan.koel.app.ui.collections.SongIndex
import phanan.koel.app.ui.components.SortSetting
import phanan.koel.app.ui.components.letterIndex
import phanan.koel.app.ui.home.seeAll
import phanan.koel.app.ui.library.LibraryDestination
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.models.PlayableSortField
import phanan.koel.shared.models.Song
import phanan.koel.shared.models.SortOrder
import phanan.koel.shared.ui.HomeBlock
import phanan.koel.shared.ui.SectionIndex

class SectionIndexTest {
    @Test
    fun collectionSongsGetTheIndexOnlyWhenLongAndSortedByTitle() {
        val songs = List(SectionIndex.MINIMUM_ITEM_COUNT) { Song(id = "$it", title = "Song $it") }

        assertEquals(2, SongIndex.ifSortedByTitle(songs, SortSetting(PlayableSortField.TITLE, SortOrder.ASC))?.firstRow)
        assertNull(SongIndex.ifSortedByTitle(songs, SortSetting(PlayableSortField.ARTIST_NAME, SortOrder.ASC)))
        assertNull(SongIndex.ifSortedByTitle(songs.drop(1), SortSetting(PlayableSortField.TITLE, SortOrder.ASC)))
    }

    @Test
    fun fingerPositionPicksALetterAndHoldsAtTheEnds() {
        assertEquals(0, letterIndex(-20f, 15f, 5))
        assertEquals(2, letterIndex(31f, 15f, 5))
        assertEquals(4, letterIndex(500f, 15f, 5))
        assertNull(letterIndex(10f, 15f, 0))
    }
}

class LibraryDestinationTest {
    @Test
    fun hidesWhatTheServerCantDo() {
        val destinations = LibraryDestination.visible(supportsPodcasts = false, supportsRadio = false, usesMediaBrowser = false, isOffline = false)

        assertFalse(LibraryDestination.Podcasts in destinations)
        assertFalse(LibraryDestination.Radio in destinations)
        assertEquals(LibraryDestination.Songs, destinations.first())
    }

    @Test
    fun theMediaBrowserComesLastOnServersThatUseIt() {
        val destinations = LibraryDestination.visible(supportsPodcasts = true, supportsRadio = true, usesMediaBrowser = true, isOffline = false)

        assertEquals(LibraryDestination.MediaBrowser, destinations.last())
        assertEquals(Route.MediaBrowser(folderId = null, name = "Media Browser"), LibraryDestination.MediaBrowser.route)
    }

    @Test
    fun radioOpensTheStations() {
        assertTrue(LibraryDestination.Radio in LibraryDestination.visible(supportsPodcasts = true, supportsRadio = true, usesMediaBrowser = false, isOffline = false))
        assertEquals(Route.RadioStations, LibraryDestination.Radio.route)
    }

    @Test
    fun offlineOnlyDownloadsRemain() {
        assertEquals(
            listOf(LibraryDestination.Downloads),
            LibraryDestination.visible(supportsPodcasts = true, supportsRadio = true, usesMediaBrowser = true, isOffline = true),
        )
    }
}

class HomeShelfTest {
    @Test
    fun shelvesOpenTheirFullList() {
        assertEquals(Route.Albums, HomeBlock.RECENTLY_ADDED_ALBUMS.seeAll)
        assertEquals(Route.Artists, HomeBlock.RANDOM_ARTISTS.seeAll)
        assertEquals(Route.Songs, HomeBlock.LEAST_PLAYED_SONGS.seeAll)
    }
}

class ServerSortTest {
    private val byTitle = SortSetting(PlayableSortField.TITLE, SortOrder.ASC)
    private val newestFirst = SortSetting(PlayableSortField.CREATED_AT, SortOrder.DESC)

    @Test
    fun aListLoadedInAnotherSortFetchesItsFirstPageInTheSavedOne() {
        assertTrue(newestFirst.needsFirstPage(loaded = byTitle, isEmpty = false, forceRefresh = false))
    }

    @Test
    fun aListAlreadyInTheSavedSortIsKept() {
        assertFalse(byTitle.needsFirstPage(loaded = byTitle, isEmpty = false, forceRefresh = false))
    }

    @Test
    fun anEmptyListOrARefreshFetchesTheFirstPage() {
        assertTrue(byTitle.needsFirstPage(loaded = byTitle, isEmpty = true, forceRefresh = false))
        assertTrue(byTitle.needsFirstPage(loaded = byTitle, isEmpty = false, forceRefresh = true))
    }
}
