package phanan.koel.app.ui.home

import kotlinx.coroutines.flow.StateFlow
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.models.Album
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.Playable
import phanan.koel.shared.stores.OverviewStore
import phanan.koel.shared.ui.HomeBlock
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable

/** The full list a shelf's header opens. */
val HomeBlock.seeAll: Route
    get() = when (this) {
        HomeBlock.RECENTLY_ADDED_ALBUMS, HomeBlock.MOST_PLAYED_ALBUMS, HomeBlock.RANDOM_ALBUMS -> Route.Albums
        HomeBlock.MOST_PLAYED_ARTISTS, HomeBlock.RECENTLY_ADDED_ARTISTS, HomeBlock.RANDOM_ARTISTS -> Route.Artists
        else -> Route.Songs
    }

/** What a shelf on Home shows. */
sealed interface HomeBlockItems {
    val isEmpty: Boolean

    data class Songs(val playables: List<Playable>) : HomeBlockItems {
        override val isEmpty get() = playables.isEmpty()
    }

    data class Albums(val albums: List<Album>) : HomeBlockItems {
        override val isEmpty get() = albums.isEmpty()
    }

    data class Artists(val artists: List<Artist>) : HomeBlockItems {
        override val isEmpty get() = artists.isEmpty()
    }
}

@Composable
fun HomeBlock.collectItems(overview: OverviewStore): HomeBlockItems = when (this) {
    HomeBlock.RECENTLY_ADDED_ALBUMS -> HomeBlockItems.Albums(overview.recentlyAddedAlbums.collected())
    HomeBlock.SIMILAR_SONGS -> HomeBlockItems.Songs(overview.similarSongs.collected())
    HomeBlock.MOST_PLAYED_ALBUMS -> HomeBlockItems.Albums(overview.mostPlayedAlbums.collected())
    HomeBlock.MOST_PLAYED_SONGS -> HomeBlockItems.Songs(overview.mostPlayedSongs.collected())
    HomeBlock.MOST_PLAYED_ARTISTS -> HomeBlockItems.Artists(overview.mostPlayedArtists.collected())
    HomeBlock.RECENTLY_ADDED_SONGS -> HomeBlockItems.Songs(overview.recentlyAddedSongs.collected())
    HomeBlock.RECENTLY_ADDED_ARTISTS -> HomeBlockItems.Artists(overview.recentlyAddedArtists.collected())
    HomeBlock.LEAST_PLAYED_SONGS -> HomeBlockItems.Songs(overview.leastPlayedSongs.collected())
    HomeBlock.RANDOM_SONGS -> HomeBlockItems.Songs(overview.randomSongs.collected())
    HomeBlock.RANDOM_ALBUMS -> HomeBlockItems.Albums(overview.randomAlbums.collected())
    HomeBlock.RANDOM_ARTISTS -> HomeBlockItems.Artists(overview.randomArtists.collected())
}

@Composable
private fun <T> StateFlow<List<T>>.collected(): List<T> = collectAsStateWithLifecycle().value
