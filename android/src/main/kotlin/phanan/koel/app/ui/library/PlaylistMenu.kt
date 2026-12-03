package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ActionsSheet
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormFieldKind
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.app.ui.components.SheetTitle
import phanan.koel.shared.models.Playlist

/** New Playlist when [playlist] is null, otherwise Edit Playlist; both offer a folder when there are folders. */
@Composable
fun PlaylistFormSheet(playlist: Playlist?, onDismiss: () -> Unit, onCreate: (Playlist) -> Unit = {}) {
    val app = LocalAppModel.current
    val folders by app.core.playlistFolders.folders.collectAsStateWithLifecycle()
    val folderField = if (folders.isEmpty()) {
        null
    } else {
        FormField("Folder", playlist?.folderId.orEmpty(), kind = FormFieldKind.Picker(listOf("" to "No folder") + folders.sortedBy { it.name.lowercase() }.map { it.id to it.name }))
    }
    FormSheet(
        title = if (playlist == null) "New Playlist" else "Edit Playlist",
        fields = listOfNotNull(
            FormField("Playlist Name", playlist?.name.orEmpty(), isRequired = true),
            FormField("Description (optional)", playlist?.description.orEmpty(), isSingleLine = false),
            folderField,
        ),
        submitLabel = if (playlist == null) "Create" else "Save",
        onDismiss = onDismiss,
    ) { values ->
        val description = values[1].ifBlank { null }
        val folderId = values.getOrNull(2)?.ifBlank { null }
        if (playlist == null) {
            val created = runCatching { app.core.playlists.create(values[0], description, folderId) }.getOrElse { throw Exception("Could not create playlist.") }
            app.messages.show("Playlist added")
            onCreate(created)
        } else {
            runCatching { app.core.playlists.update(playlist, values[0], description, folderId) }.getOrElse { throw Exception("Could not update playlist.") }
            app.messages.show("Playlist updated")
        }
    }
}

/** A playlist's long-press menu, with its Edit, Move to Folder and Delete flows. */
@Composable
fun PlaylistMenuSheet(playlist: Playlist, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var shown by remember { mutableStateOf<String?>(null) }
    when (shown) {
        "edit" -> PlaylistFormSheet(playlist, onDismiss)
        "move" -> FolderPickerSheet(playlist, onDismiss) { actions.move(playlist, it) }
        "delete" -> PlaylistDeletion(playlist, onDismiss) { actions.delete(playlist) }
        else -> ActionsSheet(onDismiss, actions.playlistMenu(playlist, onEdit = { shown = "edit" }, onMove = { shown = "move" }, onDelete = { shown = "delete" })) {
            PreviewCard(playlist.cover, playlist.name, playlist.kindLabel)
        }
    }
}

@Composable
fun PlaylistDeletion(playlist: Playlist, onDismiss: () -> Unit, onDelete: () -> Unit) {
    ConfirmDialog(
        title = "Delete playlist?",
        message = "Delete “${playlist.name}”? This cannot be undone.",
        confirmLabel = "Delete",
        onDismiss = onDismiss,
        onConfirm = onDelete,
    )
}

@Composable
fun FolderPickerSheet(playlist: Playlist, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    val app = LocalAppModel.current
    val folders by app.core.playlistFolders.folders.collectAsStateWithLifecycle()
    val options = listOf<Pair<String?, String>>(null to "No folder") + folders.sortedBy { it.name.lowercase() }.map { it.id to it.name }
    ActionsSheet(
        onDismiss,
        options.map { (id, name) ->
            MenuAction(name, if (playlist.folderId == id) Icons.Default.Check else if (id == null) Icons.Default.FolderOff else Icons.Default.Folder) {
                if (playlist.folderId != id) onPick(id)
            }
        },
    ) {
        SheetTitle("Move to Folder", Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
    }
}

@Composable
fun FolderFormSheet(onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(title = "New Folder", fields = listOf(FormField("Folder Name", isRequired = true)), submitLabel = "Create", onDismiss = onDismiss) { (name) ->
        runCatching { app.core.playlistFolders.create(name) }.getOrElse { throw Exception("Could not create folder.") }
        app.messages.show("Folder created", icon = Icons.Default.Folder)
    }
}
