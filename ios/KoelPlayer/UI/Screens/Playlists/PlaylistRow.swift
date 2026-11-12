@preconcurrency import Shared
import SwiftUI

struct PlaylistRow: View {
    let playlist: Playlist

    var body: some View {
        MediaRow(title: playlist.name, subtitle: playlist.kindLabel) {
            PlaylistArtwork(playlist: playlist, size: RowLayout.artworkSize)
        }
    }
}

/// The playlist's cover, or a symbol telling smart and standard playlists apart.
struct PlaylistArtwork: View {
    let playlist: Playlist
    let size: CGFloat

    var body: some View {
        Artwork(url: playlist.cover, size: size, cornerRadius: RowLayout.artworkCornerRadius, fallbackSymbol: playlist.isSmart ? "wand.and.sparkles" : "music.note.list")
    }
}

struct PlaylistFolderLabel: View {
    let folder: PlaylistFolder
    let playlistCount: Int

    var body: some View {
        MediaRow(title: folder.name, subtitle: PluralizingKt.pluralized(count: Int32(playlistCount), singular: "playlist")) {
            Image(systemName: "folder")
                .font(.title3)
                .foregroundStyle(.secondary)
                .frame(width: RowLayout.artworkSize, height: RowLayout.artworkSize)
        }
    }
}

/// Context menu items for a folder heading, offered only while the server can take the change.
struct PlaylistFolderMenu: View {
    let onRename: () -> Void
    let onDelete: () -> Void

    @Environment(AppModel.self) private var app

    var body: some View {
        if app.serverActions.offersLibraryChanges {
            Button("Rename…", systemImage: "pencil", action: onRename)
            Button("Delete", systemImage: "trash", role: .destructive, action: onDelete)
        }
    }
}

/// Context menu items for a playlist row.
struct PlaylistMenu: View {
    let playlist: Playlist
    let onEdit: () -> Void
    let onDelete: () -> Void

    @Environment(AppModel.self) private var app

    var body: some View {
        PlayLastButton { PlaylistActions(app: app).queue([playlist]) }

        if app.serverActions.offersEdit(playlist: playlist) {
            Button("Edit…", systemImage: "pencil", action: onEdit)
            moveMenu
        }

        if app.serverActions.offersDelete(playlist: playlist) {
            Button("Delete", systemImage: "trash", role: .destructive, action: onDelete)
        }
    }

    @ViewBuilder
    private var moveMenu: some View {
        let folders = app.core.playlistFolders.folders.value
        if !folders.isEmpty {
            Menu("Move to Folder", systemImage: "folder") {
                Picker("Folder", selection: Binding(get: { playlist.folderId }, set: { move(toFolderId: $0) })) {
                    Text("No folder").tag(String?.none)
                    ForEach(folders, id: \.id) { folder in
                        Text(folder.name).tag(Optional(folder.id))
                    }
                }
            }
        }
    }

    private func move(toFolderId folderId: String?) {
        PlaylistActions(app: app).move(playlist, toFolderId: folderId)
    }
}
