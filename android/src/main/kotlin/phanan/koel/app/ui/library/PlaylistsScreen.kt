package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.components.MenuItems
import phanan.koel.app.ui.components.OverflowMenu
import phanan.koel.app.ui.components.PlaceholderAction
import phanan.koel.app.ui.components.SwipeAction
import phanan.koel.app.ui.components.SwipeActions
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.main.Route
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.PlaylistFolder
import phanan.koel.shared.util.pluralized
import phanan.koel.app.ui.components.LibraryRow

@Composable
fun PlaylistsScreen() {
    val app = LocalAppModel.current
    val store = app.core.playlists
    val folderStore = app.core.playlistFolders
    val playlists by store.playlists.collectAsStateWithLifecycle()
    val folders by folderStore.folders.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val actions = app.entityActions
    val loading = rememberLoading {
        store.fetchAll()
        folderStore.fetchAll()
    }
    var isCreatingPlaylist by remember { mutableStateOf(false) }
    var isCreatingFolder by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Playlist?>(null) }
    var pendingDeletion by remember { mutableStateOf<Playlist?>(null) }
    var renamingFolder by remember { mutableStateOf<PlaylistFolder?>(null) }
    var removingFolder by remember { mutableStateOf<PlaylistFolder?>(null) }
    var expandedFolders by rememberSaveable { mutableStateOf(emptySet<String>()) }

    if (isCreatingPlaylist) PlaylistFormSheet(null, onDismiss = { isCreatingPlaylist = false })
    if (isCreatingFolder) FolderFormSheet(onDismiss = { isCreatingFolder = false })
    menuFor?.let { PlaylistMenuSheet(it) { menuFor = null } }
    pendingDeletion?.let { playlist -> PlaylistDeletion(playlist, { pendingDeletion = null }) { actions.delete(playlist) } }
    renamingFolder?.let { folder ->
        FormSheet(title = "Rename Folder", fields = listOf(FormField("Folder Name", folder.name, isRequired = true)), onDismiss = { renamingFolder = null }) { (name) ->
            runCatching { folderStore.rename(folder, name) }.getOrElse { throw Exception("Could not rename folder.") }
            app.messages.show("Folder renamed")
        }
    }
    removingFolder?.let { folder ->
        ConfirmDialog(
            title = "Delete folder?",
            message = "Delete “${folder.name}”? Its playlists stay in your library.",
            confirmLabel = "Delete",
            onDismiss = { removingFolder = null },
        ) {
            scope.launch {
                runCatching {
                    folderStore.remove(folder)
                    store.fetchAll()
                }
                    .onSuccess { app.messages.show("Folder deleted", icon = Icons.Default.Delete) }
                    .onFailure { app.messages.showError(message = "Could not delete folder.") }
            }
        }
    }

    RefreshableListScaffold(
        title = "Playlists",
        loading = loading,
        isEmpty = playlists.isEmpty() && folders.isEmpty(),
        placeholder = {
            ListPlaceholder(
                loading,
                emptyTitle = "No playlists",
                emptyIcon = Icons.AutoMirrored.Filled.QueueMusic,
                emptyDescription = "Create a playlist to organize your favorite songs.",
                emptyAction = PlaceholderAction("Create Playlist") { isCreatingPlaylist = true },
            )
        },
        actions = {
            OverflowMenu(
                listOf(
                    MenuAction("New Playlist", Icons.AutoMirrored.Filled.QueueMusic) { isCreatingPlaylist = true },
                    MenuAction("New Folder", Icons.Default.CreateNewFolder) { isCreatingFolder = true },
                ),
                icon = Icons.Default.Add,
                label = "Add",
            )
        },
    ) { topPadding ->
        val sortedFolders = folders.sortedBy { it.name.lowercase() }
        val folderIds = folders.map { it.id }.toSet()
        LazyColumn(contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
            sortedFolders.forEach { folder ->
                val inFolder = playlists.filter { it.folderId == folder.id }.sortedBy { it.name.lowercase() }
                val isExpanded = folder.id in expandedFolders
                item(key = "folder-${folder.id}") {
                    FolderRow(
                        folder,
                        playlistCount = inFolder.size,
                        isExpanded = isExpanded,
                        onToggle = { expandedFolders = if (isExpanded) expandedFolders - folder.id else expandedFolders + folder.id },
                        onQueue = { actions.queue(inFolder) },
                        onRename = { renamingFolder = folder },
                        onRemove = { removingFolder = folder },
                    )
                }
                if (isExpanded) {
                    items(inFolder, key = { it.id }) { playlist ->
                        SwipeablePlaylistRow(playlist, Modifier.padding(start = 16.dp), onMenu = { menuFor = playlist }, onDelete = { pendingDeletion = playlist })
                    }
                }
            }
            items(playlists.filter { it.folderId !in folderIds }.sortedBy { it.name.lowercase() }, key = { it.id }) { playlist ->
                SwipeablePlaylistRow(playlist, onMenu = { menuFor = playlist }, onDelete = { pendingDeletion = playlist })
            }
        }
    }
}

@Composable
private fun SwipeablePlaylistRow(playlist: Playlist, modifier: Modifier = Modifier, onMenu: () -> Unit, onDelete: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    SwipeActions(
        leading = listOf(SwipeAction.playLast { actions.queue(listOf(playlist)) }),
        trailing = if (app.serverActions.offersDelete(playlist)) listOf(SwipeAction.destructive("Delete", Icons.Default.Delete, onDelete)) else emptyList(),
    ) {
        PlaylistRow(playlist, modifier, onLongClick = onMenu) { app.navigator.push(Route.Playlist(playlist.id)) }
    }
}

/** A folder heading: tap to show or hide its playlists, swipe to queue them all, long-press to rename or delete. */
@Composable
private fun FolderRow(
    folder: PlaylistFolder,
    playlistCount: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onQueue: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit,
) {
    val canChangeFolder = LocalAppModel.current.serverActions.offersLibraryChanges
    var isMenuShown by remember { mutableStateOf(false) }
    Box {
        SwipeActions(leading = listOf(SwipeAction.playLast(onQueue))) {
            LibraryRow(
                title = folder.name,
                subtitle = pluralized(playlistCount, "playlist"),
                artwork = {
                    Box(Modifier.size(RowLayout.artworkSize), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = KoelColors.secondaryText, modifier = Modifier.size(26.dp))
                    }
                },
                trailing = {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = KoelColors.faintText,
                        modifier = Modifier.size(22.dp).rotate(if (isExpanded) 0f else -90f),
                    )
                },
                showsChevron = false,
                onLongClick = if (canChangeFolder) ({ isMenuShown = true }) else null,
                onClick = onToggle,
            )
        }
        DropdownMenu(expanded = isMenuShown, onDismissRequest = { isMenuShown = false }) {
            MenuItems(
                listOf(
                    MenuAction("Rename…", Icons.Default.Edit, onClick = onRename),
                    MenuAction("Delete", Icons.Default.Delete, isDestructive = true, onClick = onRemove),
                ),
            ) { isMenuShown = false }
        }
    }
}
