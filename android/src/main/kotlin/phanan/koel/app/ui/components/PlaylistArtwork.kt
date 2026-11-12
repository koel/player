package phanan.koel.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import phanan.koel.shared.models.Playlist

/** The playlist's cover, or a symbol telling smart and standard playlists apart. */
@Composable
fun PlaylistArtwork(playlist: Playlist, size: Dp) {
    Artwork(
        playlist.cover,
        size = size,
        cornerRadius = RowLayout.artworkCornerRadius,
        fallbackIcon = if (playlist.isSmart) Icons.Outlined.AutoFixHigh else Icons.AutoMirrored.Filled.QueueMusic,
    )
}
