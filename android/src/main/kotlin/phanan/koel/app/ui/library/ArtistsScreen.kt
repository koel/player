package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MicExternalOn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.Artwork
import phanan.koel.app.ui.components.SwipeAction
import phanan.koel.app.ui.components.SwipeActions
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.SortOptions
import phanan.koel.app.ui.components.LibraryRow

@Composable
fun ArtistsScreen() {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var menuFor by remember { mutableStateOf<Artist?>(null) }

    menuFor?.let { ArtistMenuSheet(it) { menuFor = null } }

    CollectionListScreen(
        title = "Artists",
        store = app.core.artists.sortedPaged(),
        sortOptions = SortOptions.artists,
        sortKey = "artists",
        empty = EmptyState("No artists", Icons.Outlined.MicExternalOn),
    ) { artist, _, modifier ->
        SwipeActions(trailing = listOf(SwipeAction.playLast { actions.playLast(artist) })) {
            LibraryRow(
                title = artist.name,
                artwork = { Artwork(artist.imageUrl, size = RowLayout.artworkSize, isCircle = true) },
                onLongClick = { menuFor = artist },
                modifier = modifier,
            ) { app.navigator.push(Route.Artist(artist.id)) }
        }
    }
}
