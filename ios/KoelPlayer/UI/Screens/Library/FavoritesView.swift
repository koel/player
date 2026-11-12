@preconcurrency import Shared
import SwiftUI

struct FavoritesView: View {
    @Environment(AppModel.self) private var app
    @State private var favorites: [any Playable] = []
    @State private var loadState = LoadState()

    private var sortOptions: [SortOption] {
        SortOptions.shared.favorites(supportsCustomOrder: app.core.session.supports(feature: .customFavoritesOrder))
    }

    var body: some View {
        PlayableListScreen(
            title: "Favorites",
            playables: favorites,
            empty: EmptyState(
                title: "No favorites",
                systemImage: "heart",
                description: Text("Tap the \(Image(systemName: "heart")) icon in a song’s menu to mark it as favorite.")
            ),
            loading: ListLoading(loadState) { Task { await fetch() } },
            refresh: { await fetch(forceRefresh: true) },
            sort: ListSort(options: sortOptions, key: "favorites.sort", fallback: SortSetting(field: sortOptions[0].field, order: .asc)),
            removal: unfavoriteAction
        )
        .task {
            for await next in app.core.favorites.items { favorites = next }
        }
        .task { await fetch() }
    }

    private var unfavoriteAction: ((any Playable) -> PlayableRow.Removal)? {
        guard app.serverActions.offersLibraryChanges else { return nil }
        return { playable in unfavorite(playable) }
    }

    private func unfavorite(_ playable: any Playable) -> PlayableRow.Removal {
        PlayableRow.Removal(title: "Undo Favorite", systemImage: "heart.slash") {
            Task {
                do {
                    try await app.core.favorites.unlike(playable: playable)
                } catch {
                    app.toasts.showError()
                }
            }
        }
    }

    private func fetch(forceRefresh: Bool = false) async {
        await loadState.load { _ = try await app.core.favorites.fetch(forceRefresh: forceRefresh) }
    }
}
