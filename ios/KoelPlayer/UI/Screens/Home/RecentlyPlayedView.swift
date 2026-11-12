@preconcurrency import Shared
import SwiftUI

struct RecentlyPlayedView: View {
    @Environment(AppModel.self) private var app

    var body: some View {
        RecentlyPlayedList(store: app.core.recentlyPlayed)
    }
}

private struct RecentlyPlayedList: View {
    let store: RecentlyPlayedStore

    @State private var playables: Live<[any Playable]>
    @State private var loadState = LoadState()

    init(store: RecentlyPlayedStore) {
        self.store = store
        _playables = State(initialValue: Live(store.items))
    }

    /// The store stays loaded across visits, so only an unloaded store has anything to wait for.
    private var isPending: Bool {
        loadState.isLoading || (!store.loaded.value.boolValue && !loadState.hasFailed)
    }

    var body: some View {
        PlayableListScreen(
            title: "Recently Played",
            playables: playables.value,
            empty: EmptyState(title: "No recently played songs", systemImage: "clock", description: Text("You have not played any songs yet.")),
            loading: ListLoading(isPending: isPending, hasFailed: loadState.hasFailed) { Task { await fetch() } }
        )
        .task {
            if !store.loaded.value.boolValue { await fetch() }
        }
    }

    private func fetch() async {
        await loadState.load { _ = try await store.fetch() }
    }
}
