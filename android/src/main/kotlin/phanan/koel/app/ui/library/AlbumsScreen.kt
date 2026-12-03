package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.Artwork
import phanan.koel.app.ui.components.ArtworkCard
import phanan.koel.app.ui.components.LibraryRow
import phanan.koel.app.ui.components.SortSetting
import phanan.koel.app.ui.components.SwipeAction
import phanan.koel.app.ui.components.SwipeActions
import phanan.koel.app.ui.main.Route
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelType
import phanan.koel.shared.models.Album
import phanan.koel.shared.models.AlbumSortField
import phanan.koel.shared.models.SortOptions

@Composable
fun AlbumsScreen() {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var menuFor by remember { mutableStateOf<Album?>(null) }

    menuFor?.let { AlbumMenuSheet(it) { menuFor = null } }

    CollectionListScreen(
        title = "Albums",
        store = app.core.albums.sortedPaged(),
        sortOptions = SortOptions.albums,
        sortKey = "albums",
        empty = EmptyState("No albums", Icons.Outlined.AutoAwesomeMotion),
        card = { album, sort ->
            val year = album.year
            val subtitle = if (isSortedByYear(sort) && year != null) "${album.artistName} · $year" else album.artistName
            ArtworkCard(album.cover, album.name, subtitle = subtitle, size = null, onLongClick = { menuFor = album }) {
                app.navigator.push(Route.Album(album.id))
            }
        },
    ) { album, sort, modifier ->
        val year = album.year
        SwipeActions(leading = listOf(SwipeAction.queue { actions.playLast(album) })) {
            LibraryRow(
                title = album.name,
                subtitle = album.artistName,
                artwork = { Artwork(album.cover, size = 40.dp) },
                artworkWidth = 40.dp,
                trailing = if (isSortedByYear(sort) && year != null) {
                    { Text(year.toString(), fontSize = KoelType.footnote.fontSize, color = KoelColors.secondaryText) }
                } else {
                    null
                },
                onLongClick = { menuFor = album },
                modifier = modifier,
            ) { app.navigator.push(Route.Album(album.id)) }
        }
    }
}

private fun isSortedByYear(sort: SortSetting) = sort.field == AlbumSortField.YEAR
