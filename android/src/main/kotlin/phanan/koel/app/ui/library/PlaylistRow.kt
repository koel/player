package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.shared.models.Playlist
import phanan.koel.app.ui.components.LibraryRow
import phanan.koel.app.ui.components.PlaylistArtwork

@Composable
fun PlaylistRow(playlist: Playlist, modifier: Modifier = Modifier, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    LibraryRow(
        title = playlist.name,
        subtitle = playlist.kindLabel,
        artwork = { PlaylistArtwork(playlist, size = RowLayout.artworkSize) },
        onLongClick = onLongClick,
        modifier = modifier,
        onClick = onClick,
    )
}
