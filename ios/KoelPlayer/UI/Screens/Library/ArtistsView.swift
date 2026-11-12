@preconcurrency import Shared
import SwiftUI

struct ArtistsView: View {
    @Environment(AppModel.self) private var app
    @State private var editingArtist: Artist?

    var body: some View {
        CollectionListScreen(
            title: "Artists",
            store: app.core.artists,
            sortOptions: SortOptions.shared.artists,
            sortKey: "artists.sort",
            empty: EmptyState(title: "No artists", systemImage: "music.microphone")
        ) { artist, _ in
            ArtistRow(artist: artist) { editingArtist = artist }
        }
        .artistEditSheet($editingArtist)
    }
}

private struct ArtistRow: View {
    let artist: Artist
    let onEdit: () -> Void

    @Environment(AppModel.self) private var app

    var body: some View {
        NavigationLink(value: Route.artist(id: artist.id)) {
            MediaRow(title: artist.name) {
                Artwork(url: artist.imageUrl, size: RowLayout.artworkSize, isCircle: true)
            }
        }
        .contextMenu {
            ArtistMenu(artist: artist, onEdit: onEdit)
        } preview: {
            ArtistPreview(artist: artist)
        }
        .swipeActions(edge: .trailing) {
            PlayLastSwipeButton {
                CollectionQueueActions.artist(artist, app: app).playLast()
            }
        }
    }
}
