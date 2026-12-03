@preconcurrency import Shared
import SwiftUI

struct PlaylistsView: View {
    private enum Sheet: Identifiable {
        case newPlaylist
        case newFolder
        case edit(Playlist)
        case renameFolder(PlaylistFolder)

        var id: String {
            switch self {
            case .newPlaylist: "new-playlist"
            case .newFolder: "new-folder"
            case .edit(let playlist): "edit:\(playlist.id)"
            case .renameFolder(let folder): "rename-folder:\(folder.id)"
            }
        }
    }

    @Environment(AppModel.self) private var app
    @State private var playlists: [Playlist] = []
    @State private var folders: [PlaylistFolder] = []
    @State private var expandedFolderIds: Set<String> = []
    @State private var loadState = LoadState()
    @State private var sheet: Sheet?
    @State private var playlistPendingDeletion: Playlist?
    @State private var folderPendingDeletion: PlaylistFolder?

    var body: some View {
        let library = PlaylistLibrary(playlists: playlists, folders: folders)

        List {
            Group {
                ForEach(library.folderGroups) { group in
                    DisclosureGroup(isExpanded: expansion(of: group.folder)) {
                        ForEach(group.playlists, id: \.id, content: playlistLink)
                    } label: {
                        PlaylistFolderLabel(folder: group.folder, playlistCount: group.playlists.count)
                            .contextMenu {
                                PlaylistFolderMenu(
                                    onRename: { sheet = .renameFolder(group.folder) },
                                    onDelete: { folderPendingDeletion = group.folder }
                                )
                            }
                    }
                    .swipeActions(edge: .leading) {
                        queueButton(for: group.playlists)
                    }
                }
                ForEach(library.rootPlaylists, id: \.id, content: playlistLink)
            }
            .brandListRow()
        }
        .overlay {
            ListStateOverlay(isEmpty: playlists.isEmpty && folders.isEmpty, loadState: loadState, retry: { Task { await refresh() } }) {
                EmptyState.noPlaylists { sheet = .newPlaylist }
            }
        }
        .navigationTitle("Playlists")
        .brandList()
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Menu {
                    Button("New Playlist", systemImage: "music.note.list") { sheet = .newPlaylist }
                    Button("New Folder", systemImage: "folder.badge.plus") { sheet = .newFolder }
                } label: {
                    Label("Add", systemImage: "plus")
                }
            }
        }
        .refreshable { await refresh() }
        .task {
            for await value in app.core.playlists.playlists { playlists = value }
        }
        .task {
            for await value in app.core.playlistFolders.folders { folders = value }
        }
        .task { await refresh() }
        .sheet(item: $sheet) { sheet in
            switch sheet {
            case .newPlaylist: PlaylistFormSheet(mode: .create)
            case .newFolder: PlaylistFolderFormSheet()
            case .edit(let playlist): PlaylistFormSheet(mode: .edit(playlist))
            case .renameFolder(let folder): PlaylistFolderFormSheet(folder: folder)
            }
        }
        .playlistDeletionConfirmation($playlistPendingDeletion) { playlist in
            PlaylistActions(app: app).delete(playlist)
        }
        .destructiveConfirmation(
            "Delete folder?",
            item: $folderPendingDeletion,
            actionLabel: "Delete",
            message: { "Delete \"\($0.name)\"? Its playlists stay in your library." },
            action: { PlaylistActions(app: app).delete($0) }
        )
    }

    private func playlistLink(_ playlist: Playlist) -> some View {
        NavigationLink(value: Route.playlist(id: playlist.id)) {
            PlaylistRow(playlist: playlist)
        }
        .swipeActions(edge: .leading) {
            queueButton(for: [playlist])
        }
        .swipeActions(edge: .trailing) {
            if app.serverActions.offersDelete(playlist: playlist) {
                ConfirmedRemovalSwipeButton(title: "Delete", systemImage: "trash") { playlistPendingDeletion = playlist }
            }
        }
        .contextMenu {
            PlaylistMenu(
                playlist: playlist,
                onEdit: { sheet = .edit(playlist) },
                onDelete: { playlistPendingDeletion = playlist }
            )
        } preview: {
            PlaylistPreview(playlist: playlist)
        }
    }

    private func queueButton(for playlists: [Playlist]) -> some View {
        PlayLastSwipeButton {
            PlaylistActions(app: app).queue(playlists)
        }
    }

    private func expansion(of folder: PlaylistFolder) -> Binding<Bool> {
        Binding(
            get: { expandedFolderIds.contains(folder.id) },
            set: { isExpanded in
                if isExpanded {
                    expandedFolderIds.insert(folder.id)
                } else {
                    expandedFolderIds.remove(folder.id)
                }
            }
        )
    }

    private func refresh() async {
        await loadState.load {
            try await app.core.playlists.fetchAll()
            try await app.core.playlistFolders.fetchAll()
        }
    }
}
