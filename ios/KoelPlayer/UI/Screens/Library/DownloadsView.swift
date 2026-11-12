@preconcurrency import Shared
import SwiftUI

struct DownloadsView: View {
    @Environment(AppModel.self) private var app

    var body: some View {
        DownloadsList(downloads: app.core.downloads)
    }
}

private struct DownloadsList: View {
    let downloads: DownloadStore

    @State private var playables: Live<[any Playable]>
    @State private var isConfirmingRemoveAll = false

    init(downloads: DownloadStore) {
        self.downloads = downloads
        _playables = State(initialValue: Live(downloads.playables))
    }

    var body: some View {
        PlayableListScreen(
            title: "Downloaded",
            playables: playables.value,
            empty: EmptyState(
                title: "No downloaded songs",
                systemImage: "arrow.down.circle",
                description: Text("Tap the \(Image(systemName: "arrow.down.circle")) icon next to a song to download it for offline playback.")
            ),
            sort: ListSort(options: SortOptions.shared.songs, key: "downloads.sort", fallback: SortSetting(field: PlayableSortField.shared.TITLE, order: .asc)),
            removal: { playable in
                PlayableRow.Removal(title: "Remove", systemImage: "minus.circle") { downloads.remove(playable: playable) }
            }
        ) { isEmpty in
            if !isEmpty {
                ToolbarItem(placement: .primaryAction) {
                    Button("Remove all", systemImage: "arrow.down.circle.dotted", role: .destructive) {
                        isConfirmingRemoveAll = true
                    }
                }
            }
        }
        .removeAllDownloadsConfirmation(isPresented: $isConfirmingRemoveAll)
    }
}

extension View {
    func removeAllDownloadsConfirmation(isPresented: Binding<Bool>) -> some View {
        modifier(RemoveAllDownloadsConfirmation(isPresented: isPresented))
    }
}

private struct RemoveAllDownloadsConfirmation: ViewModifier {
    @Binding var isPresented: Bool

    @Environment(AppModel.self) private var app

    func body(content: Content) -> some View {
        content.confirmationDialog("Remove all downloads?", isPresented: $isPresented, titleVisibility: .visible) {
            Button("Remove all downloads", role: .destructive) {
                app.core.downloads.clear()
            }
        } message: {
            Text("Downloaded songs will no longer play without a connection.")
        }
    }
}
