package phanan.koel.shared.models

import kotlin.test.Test
import kotlin.test.assertEquals

class SortOptionsTest {
    @Test
    fun customOrderComesFirstOnlyWhenTheServerSupportsIt() {
        assertEquals(listOf("position", "title", "artist_name", "created_at"), SortOptions.favorites(supportsCustomOrder = true).map { it.field })
        assertEquals(listOf("title", "artist_name", "created_at"), SortOptions.favorites(supportsCustomOrder = false).map { it.field })
        assertEquals(SortOptions.favorites(supportsCustomOrder = true), SortOptions.playlistSongs(supportsCustomOrder = true))
        assertEquals(SortOptions.favorites(supportsCustomOrder = false), SortOptions.playlistSongs(supportsCustomOrder = false))
    }

    @Test
    fun everySortedListOffersNamedFields() {
        assertEquals(listOf("Title", "Artist", "Recently added"), SortOptions.songs.map { it.label })
        assertEquals(listOf("name", "artist_name", "year", "created_at"), SortOptions.albums.map { it.field })
        assertEquals(listOf("name", "created_at"), SortOptions.artists.map { it.field })
        assertEquals(listOf("Title", "Artist", "Album or podcast"), SortOptions.genreSongs.map { it.label })
        assertEquals(listOf("Track number", "Title", "Recently added"), SortOptions.albumSongs.map { it.label })
        assertEquals(listOf("title", "album_name", "created_at"), SortOptions.artistSongs.map { it.field })
        assertEquals(listOf("title", "created_at"), SortOptions.podcastEpisodes.map { it.field })
    }

    @Test
    fun podcastsOfferEachSortOptionByItsSavedId() {
        assertEquals(PodcastSortOption.LAST_PLAYED, PodcastSortOption.entries.first())
        assertEquals(
            listOf(
                SortOption("lastPlayedAt", "Last played"),
                SortOption("subscribedAt", "Subscribed"),
                SortOption("title", "Title"),
                SortOption("author", "Author"),
            ),
            SortOptions.podcasts,
        )
    }

    @Test
    fun unknownSavedPodcastSortsFallBackToLastPlayed() {
        assertEquals(PodcastSortOption.TITLE, PodcastSortOption.withId("title"))
        assertEquals(PodcastSortOption.LAST_PLAYED, PodcastSortOption.withId("popularity"))
        assertEquals(PodcastSortField.AUTHOR, PodcastSortOption.AUTHOR.field)
    }

    @Test
    fun lastPlayedSortsTheMostRecentFirst() {
        val podcasts = listOf(
            Podcast(id = "1", title = "Zebra", lastPlayedAt = "2024-01-01"),
            Podcast(id = "2", title = "Apple", lastPlayedAt = "2024-06-01"),
        )

        assertEquals(listOf("2", "1"), podcasts.sorted(PodcastSortOption.LAST_PLAYED.field, SortOrder.DESC).map { it.id })
    }
}
