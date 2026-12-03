@preconcurrency import Shared
import SwiftUI

/// A folder of the server's library: its subfolders, then its own songs a page at a time. No folder is the top.
struct MediaBrowserView: View {
    static let rootTitle = "Media Browser"

    let folderId: String?
    let name: String

    @Environment(AppModel.self) private var app
    @State private var subfolders: [Folder] = []
    @State private var loadedSongs: [any Playable] = []
    @State private var songs: [any Playable] = []
    /// Kept apart from the songs, as the song store forgets file names when another screen loads the same song.
    @State private var fileNames: [String: String] = [:]
    @State private var nextCursor: String?
    @State private var loadState = LoadState()

    private var isEmpty: Bool {
        subfolders.isEmpty && loadedSongs.isEmpty
    }

    var body: some View {
        List {
            Group {
                ForEach(subfolders, id: \.id) { folder in
                    NavigationLink(value: Route.mediaBrowser(folderId: folder.id, name: folder.name)) {
                        FolderRow(folder: folder)
                    }
                    .contextMenu {
                        CollectionQueueMenuSection(queue: .folder(folder, app: app))
                    }
                }

                ForEach(songs, id: \.id) { song in
                    PlayableRow(playable: song, style: .file(name: fileNames[song.id] ?? song.title))
                }

                NextPageRow(hasMore: nextCursor != nil, loadedCount: loadedSongs.count, loadState: loadState, load: loadMoreSongs)
            }
            .brandListRow()
        }
        .navigationTitle(name)
        .brandList()
        .refreshable { await refresh() }
        .overlay {
            ListStateOverlay(isEmpty: isEmpty, loadState: loadState, retry: { Task { await refresh() } }) {
                EmptyState(title: "This folder is empty", systemImage: "folder")
            }
        }
        .collect(app.core.playables.live(playables: loadedSongs), id: loadedSongs.map(\.id)) { songs = $0 }
        .task {
            if isEmpty { await refresh() }
        }
    }

    private func refresh() async {
        await loadState.refresh(hasItems: !isEmpty) {
            let folders = try await app.core.mediaBrowser.fetchSubfolders(folderId: folderId)
            let page = try await app.core.mediaBrowser.fetchSongPage(folderId: folderId, cursor: nil)
            return (folders, page)
        } apply: { folders, page in
            subfolders = folders
            loadedSongs = page.items.compactMap { $0 as? any Playable }
            fileNames = Self.fileNames(of: loadedSongs)
            nextCursor = page.nextCursor
        }
    }

    private func loadMoreSongs() async {
        guard let cursor = nextCursor else { return }
        await loadState.load {
            try await app.core.mediaBrowser.fetchSongPage(folderId: folderId, cursor: cursor)
        } apply: { page in
            let loadedIds = Set(loadedSongs.map(\.id))
            let newSongs = page.items.compactMap { $0 as? any Playable }.filter { !loadedIds.contains($0.id) }
            loadedSongs += newSongs
            fileNames.merge(Self.fileNames(of: newSongs)) { _, new in new }
            nextCursor = page.nextCursor
        }
    }

    private static func fileNames(of songs: [any Playable]) -> [String: String] {
        Dictionary(songs.compactMap { song in (song as? Song)?.basename.map { (song.id, $0) } }, uniquingKeysWith: { _, last in last })
    }
}

private struct FolderRow: View {
    let folder: Folder

    var body: some View {
        MediaRow(title: folder.name) {
            Image(systemName: folder.isUploads ? "folder.badge.person.crop" : "folder")
                .foregroundStyle(.secondary)
                .frame(width: RowLayout.fileIconWidth)
        }
    }
}
