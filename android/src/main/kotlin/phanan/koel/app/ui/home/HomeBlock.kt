package phanan.koel.app.ui.home

import kotlinx.coroutines.flow.StateFlow
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.stores.OverviewStore
import phanan.koel.shared.ui.HomeBlock

/** The full list a shelf's header opens. */
val HomeBlock.seeAll: Route
    get() = when (this) {
        HomeBlock.RECENTLY_ADDED_ALBUMS, HomeBlock.MOST_PLAYED_ALBUMS, HomeBlock.RANDOM_ALBUMS -> Route.Albums
        HomeBlock.MOST_PLAYED_ARTISTS, HomeBlock.RECENTLY_ADDED_ARTISTS, HomeBlock.RANDOM_ARTISTS -> Route.Artists
        else -> Route.Songs
    }

fun HomeBlock.items(overview: OverviewStore): StateFlow<List<Any>> = when (this) {
    HomeBlock.RECENTLY_ADDED_ALBUMS -> overview.recentlyAddedAlbums
    HomeBlock.SIMILAR_SONGS -> overview.similarSongs
    HomeBlock.MOST_PLAYED_ALBUMS -> overview.mostPlayedAlbums
    HomeBlock.MOST_PLAYED_SONGS -> overview.mostPlayedSongs
    HomeBlock.MOST_PLAYED_ARTISTS -> overview.mostPlayedArtists
    HomeBlock.RECENTLY_ADDED_SONGS -> overview.recentlyAddedSongs
    HomeBlock.RECENTLY_ADDED_ARTISTS -> overview.recentlyAddedArtists
    HomeBlock.LEAST_PLAYED_SONGS -> overview.leastPlayedSongs
    HomeBlock.RANDOM_SONGS -> overview.randomSongs
    HomeBlock.RANDOM_ALBUMS -> overview.randomAlbums
    HomeBlock.RANDOM_ARTISTS -> overview.randomArtists
}
