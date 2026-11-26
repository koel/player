package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ActionsSheet
import phanan.koel.app.ui.components.LibraryRow
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.LoadMore
import phanan.koel.app.ui.components.PlayableRow
import phanan.koel.app.ui.components.PlayableRowStyle
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.main.Route
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelType
import phanan.koel.shared.models.Folder
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.Song

const val MediaBrowserTitle = "Media Browser"

private val FolderIconWidth = 24.dp

/** A folder of the server's library: its subfolders, then its own songs a page at a time. No folder is the top. */
@Composable
fun MediaBrowserScreen(folderId: String?, name: String) {
    val app = LocalAppModel.current
    val subfolders = retain(folderId) { mutableStateListOf<Folder>() }
    val songs = retain(folderId) { mutableStateListOf<Playable>() }
    /* The song store forgets file names when another screen loads the same song, so they're kept here. */
    val fileNames = retain(folderId) { mutableStateMapOf<String, String>() }
    var nextCursor by retain(folderId) { mutableStateOf<String?>(null) }
    var folderMenu by remember { mutableStateOf<Folder?>(null) }

    fun keepFileNames(loaded: List<Playable>) {
        loaded.forEach { song -> (song as? Song)?.basename?.let { fileNames[song.id] = it } }
    }

    val loading = rememberLoading(folderId.orEmpty()) {
        val folders = app.core.mediaBrowser.fetchSubfolders(folderId)
        val page = app.core.mediaBrowser.fetchSongPage(folderId)
        subfolders.clear()
        subfolders.addAll(folders)
        songs.clear()
        songs.addAll(page.items)
        fileNames.clear()
        keepFileNames(page.items)
        nextCursor = page.nextCursor
    }

    suspend fun loadMoreSongs() {
        val cursor = nextCursor ?: return
        val page = app.core.mediaBrowser.fetchSongPage(folderId, cursor)
        val newSongs = page.items.filter { new -> songs.none { it.id == new.id } }
        songs.addAll(newSongs)
        keepFileNames(newSongs)
        nextCursor = page.nextCursor
    }

    folderMenu?.let { folder ->
        ActionsSheet({ folderMenu = null }, app.entityActions.folderMenu(folder)) { FolderPreview(folder) }
    }

    RefreshableListScaffold(
        title = name,
        loading = loading,
        isEmpty = subfolders.isEmpty() && songs.isEmpty(),
        placeholder = { ListPlaceholder(loading, "This folder is empty", emptyIcon = Icons.Outlined.Folder) },
    ) { topPadding ->
        LazyColumn(contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
            items(subfolders, key = { "folder-${it.id}" }) { folder ->
                LibraryRow(
                    title = folder.name,
                    artwork = { FolderIcon(folder) },
                    artworkWidth = FolderIconWidth,
                    onLongClick = { folderMenu = folder },
                ) {
                    app.navigator.push(Route.MediaBrowser(folder.id, folder.name))
                }
            }
            items(songs, key = { it.id }) { song ->
                PlayableRow(song, style = PlayableRowStyle.File, fileName = fileNames[song.id])
            }
            if (nextCursor != null) {
                item(key = "load-more") { LoadMore(songs.size) { loadMoreSongs() } }
            }
        }
    }
}

@Composable
private fun FolderIcon(folder: Folder) {
    Icon(
        if (folder.isUploads) Icons.Outlined.FolderShared else Icons.Outlined.Folder,
        contentDescription = null,
        tint = KoelColors.secondaryText,
        modifier = Modifier.width(FolderIconWidth),
    )
}

@Composable
private fun FolderPreview(folder: Folder) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FolderIcon(folder)
        Text(folder.name, fontSize = KoelType.title3.fontSize, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
