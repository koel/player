@preconcurrency import Shared
import SwiftUI

struct AlbumsView: View {
    @Environment(AppModel.self) private var app
    @State private var containerWidth: CGFloat = 0
    @State private var editingAlbum: Album?

    var body: some View {
        CollectionListScreen(
            title: "Albums",
            store: app.core.albums,
            sortOptions: SortOptions.shared.albums,
            sortKey: "albums.sort",
            layoutKey: "albums",
            empty: EmptyState(title: "No albums", systemImage: "square.stack")
        ) { album, sort in
            AlbumRow(album: album, showsYear: isSortedByYear(sort)) { editingAlbum = album }
        } grid: { albums, sort in
            let gridLayout = GridLayout(containerWidth: containerWidth)
            AlbumGrid(albums: albums, layout: gridLayout, showsYear: isSortedByYear(sort)) { editingAlbum = $0 }
                .padding(.vertical, gridLayout.padding)
        }
        .onGeometryChange(for: CGFloat.self, of: \.size.width) { containerWidth = $0 }
        .albumEditSheet($editingAlbum)
    }

    private func isSortedByYear(_ sort: SortSetting) -> Bool {
        sort.field == AlbumSortField.shared.YEAR
    }
}

/// Flutter's albums list row: a small cover, the album and its artist, and the year when sorted by it.
private struct AlbumRow: View {
    let album: Album
    let showsYear: Bool
    let onEdit: () -> Void

    @Environment(AppModel.self) private var app

    var body: some View {
        NavigationLink(value: Route.album(id: album.id)) {
            HStack {
                MediaRow(title: album.name, subtitle: album.artistName) {
                    Artwork(url: album.cover, size: 40)
                }
                if showsYear, let year = album.year {
                    Spacer()
                    Text(String(year.intValue))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
        }
        .contextMenu {
            AlbumMenu(album: album, onEdit: onEdit)
        } preview: {
            AlbumPreview(album: album)
        }
        .swipeActions(edge: .leading) {
            QueueSwipeButton {
                CollectionQueueActions.album(album, app: app).playLast()
            }
        }
    }
}

/// Pushes with a button rather than a NavigationLink, which would get a List row's disclosure chevron inside the Library.
struct AlbumGridCard: View {
    let album: Album
    let size: CGFloat
    let showsYear: Bool
    let onEdit: () -> Void

    @Environment(AppModel.self) private var app

    private var subtitle: String {
        guard showsYear, let year = album.year else { return album.artistName }
        return "\(album.artistName) · \(year.intValue)"
    }

    var body: some View {
        Button {
            app.navigator.push(.album(id: album.id))
        } label: {
            ArtworkCard(artworkUrl: album.cover, title: album.name, subtitle: subtitle, size: size)
        }
        .buttonStyle(.plain)
        .contextMenu {
            AlbumMenu(album: album, onEdit: onEdit)
        } preview: {
            AlbumPreview(album: album)
        }
    }
}
