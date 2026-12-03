@preconcurrency import Shared
import SwiftUI

/// The playlist's cover, or a symbol telling smart and standard playlists apart.
struct PlaylistArtwork: View {
    let playlist: Playlist
    let size: CGFloat

    var body: some View {
        Artwork(url: playlist.cover, size: size, cornerRadius: RowLayout.artworkCornerRadius, fallbackSymbol: playlist.isSmart ? "wand.and.sparkles" : "music.note.list")
    }
}
