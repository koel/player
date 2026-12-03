package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ArtworkWithOverlay
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.NowPlayingIndicator
import phanan.koel.app.ui.components.PlaceholderAction
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.components.SwipeAction
import phanan.koel.app.ui.components.SwipeActions
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.shared.models.RadioStation
import phanan.koel.app.ui.components.LibraryRow
import phanan.koel.app.ui.components.RadioStationLogo

@Composable
fun RadioStationsScreen() {
    val app = LocalAppModel.current
    val stations by app.core.radioStations.stations.collectAsStateWithLifecycle()
    val user by app.core.auth.currentUser.collectAsStateWithLifecycle()
    val canAddStations = user?.canManageRadioStations == true
    val state by app.core.player.state.collectAsStateWithLifecycle()
    val loading = rememberLoading { app.core.radioStations.fetchAll() }
    val actions = app.entityActions
    var isAdding by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<RadioStation?>(null) }
    var pendingDeletion by remember { mutableStateOf<RadioStation?>(null) }

    if (isAdding) RadioStationFormSheet(null, onDismiss = { isAdding = false })
    menuFor?.let { RadioStationMenuSheet(it) { menuFor = null } }
    pendingDeletion?.let { station -> RadioStationDeletion(station, { pendingDeletion = null }) { actions.delete(station) } }

    RefreshableListScaffold(
        title = "Radio",
        loading = loading,
        isEmpty = stations.isEmpty(),
        placeholder = {
            ListPlaceholder(
                loading,
                emptyTitle = "No radio stations",
                emptyIcon = Icons.Outlined.CellTower,
                emptyDescription = "No radio stations available.",
                emptyAction = if (canAddStations) PlaceholderAction("Add a Station") { isAdding = true } else null,
            )
        },
        actions = {
            if (canAddStations) {
                IconButton(onClick = { isAdding = true }) { Icon(Icons.Default.Add, contentDescription = "New Station") }
            }
        },
    ) { topPadding ->
        LazyColumn(contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
            items(stations.sortedBy { it.name.lowercase() }, key = { it.id }) { station ->
                SwipeActions(
                    trailing = if (app.serverActions.offersDelete(station)) {
                        listOf(SwipeAction.destructive("Delete", Icons.Default.Delete) { pendingDeletion = station })
                    } else {
                        emptyList()
                    },
                ) {
                    LibraryRow(
                        title = station.name,
                        subtitle = station.description,
                        artwork = {
                            ArtworkWithOverlay(size = RowLayout.artworkSize, isOverlaid = actions.isCurrent(station, state), artwork = { RadioStationLogo(station, RowLayout.artworkSize) }) {
                                NowPlayingIndicator(isPlaying = actions.isLive(station, state))
                            }
                        },
                        trailing = {
                            if (station.favorite) {
                                Icon(Icons.Default.Favorite, contentDescription = "Favorite", tint = KoelColors.secondaryText, modifier = Modifier.size(14.dp))
                            }
                        },
                        showsChevron = false,
                        onLongClick = { menuFor = station },
                    ) { actions.play(station) }
                }
            }
        }
    }
}
