package phanan.koel.shared.models

data class SortOption(val field: String, val label: String)

/** The sort fields each list offers, matching the Flutter app's sort menus. */
object SortOptions {
    private val title = SortOption(PlayableSortField.TITLE, "Title")
    private val artist = SortOption(PlayableSortField.ARTIST_NAME, "Artist")
    private val album = SortOption(PlayableSortField.ALBUM_NAME, "Album or podcast")
    private val track = SortOption(PlayableSortField.TRACK, "Track number")
    private val customOrder = SortOption(PlayableSortField.POSITION, "Custom order")
    private val recentlyAdded = SortOption(PlayableSortField.CREATED_AT, "Recently added")
    private val name = SortOption(AlbumSortField.NAME, "Name")
    private val year = SortOption(AlbumSortField.YEAR, "Year")

    val songs = listOf(title, artist, recentlyAdded)
    val albums = listOf(name, artist, year, recentlyAdded)
    val artists = listOf(name, recentlyAdded)
    val genreSongs = listOf(title, artist, album)
    val albumSongs = listOf(track, title, recentlyAdded)
    val artistSongs = listOf(title, album, recentlyAdded)
    val podcastEpisodes = listOf(title, recentlyAdded)
    val podcasts = PodcastSortOption.entries.map { SortOption(it.id, it.label) }

    /** Servers that keep a custom order offer it first, as the default. */
    fun playlistSongs(supportsCustomOrder: Boolean) = customOrderable(supportsCustomOrder)

    fun favorites(supportsCustomOrder: Boolean) = customOrderable(supportsCustomOrder)

    private fun customOrderable(supportsCustomOrder: Boolean) =
        (if (supportsCustomOrder) listOf(customOrder) else emptyList()) + listOf(title, artist, recentlyAdded)
}

/** The ways Podcasts can be sorted. [id] is the field a saved sort keeps. */
enum class PodcastSortOption(val id: String, val label: String, val field: PodcastSortField) {
    LAST_PLAYED("lastPlayedAt", "Last played", PodcastSortField.LAST_PLAYED_AT),
    SUBSCRIBED("subscribedAt", "Subscribed", PodcastSortField.SUBSCRIBED_AT),
    TITLE("title", "Title", PodcastSortField.TITLE),
    AUTHOR("author", "Author", PodcastSortField.AUTHOR),
    ;

    companion object {
        fun withId(id: String) = entries.firstOrNull { it.id == id } ?: LAST_PLAYED
    }
}
