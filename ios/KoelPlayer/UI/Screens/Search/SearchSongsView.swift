@preconcurrency import Shared
import SwiftUI

/// Every song matching a search, behind the Songs section's heading.
struct SearchSongsView: View {
    let keywords: String

    @Environment(AppModel.self) private var app
    @State private var playables: [any Playable] = []
    @State private var loadState = LoadState()

    var body: some View {
        PlayableListScreen(
            title: keywords,
            playables: playables,
            empty: ContentUnavailableView.search(text: keywords),
            loading: ListLoading(loadState) { Task { await load() } },
            isFilterable: false,
            isLargeTitle: false
        )
        .task { await load() }
        .collect(app.core.playables.live(playables: playables), id: playables.map(\.id)) { playables = $0 }
    }

    private func load() async {
        await loadState.load { playables = try await app.core.search.searchPlayables(keywords: keywords) }
    }
}
