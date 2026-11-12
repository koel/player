@preconcurrency import Shared
import SwiftUI

struct PodcastsView: View {
    @Environment(AppModel.self) private var app
    @State private var podcasts: [Podcast] = []
    @State private var newEpisodes: [any Playable] = []
    @State private var loadState = LoadState()
    @State private var isAddingPodcast = false
    @State private var podcastPendingUnsubscribe: Podcast?
    @State private var sort = SortSetting.remembered(for: Self.sortKey, default: SortSetting(field: PodcastSortOption.lastPlayed.id, order: .desc))

    private static let sortKey = "podcasts.sort"

    private var sortField: PodcastSortField {
        PodcastSortOption.companion.withId(id: sort.field).field
    }

    var body: some View {
        let sortedPodcasts = PodcastSortingKt.sorted(podcasts, field: sortField, order: sort.order)

        List {
            if !newEpisodes.isEmpty {
                SectionHeader(title: "New Episodes")
                    .listRowInsets(SectionHeader.listRowInsets(top: 8))
                    .brandListRow()
                    .listRowSeparator(.hidden)
                PlayableListContent(playables: newEpisodes)
                    .brandListRow()
                if !sortedPodcasts.isEmpty {
                    SectionHeader(title: "All Podcasts")
                        .listRowInsets(SectionHeader.listRowInsets(top: SectionHeader.sectionGap))
                        .brandListRow()
                        .listRowSeparator(.hidden)
                }
            }

            ForEach(sortedPodcasts, id: \.id) { podcast in
                NavigationLink(value: Route.podcast(id: podcast.id)) {
                    PodcastRow(podcast: podcast)
                }
                .contextMenu {
                    PodcastMenu(podcast: podcast) { podcastPendingUnsubscribe = podcast }
                } preview: {
                    PodcastPreview(podcast: podcast)
                }
                .swipeActions(edge: .trailing) {
                    if app.serverActions.offersLibraryChanges {
                        ConfirmedRemovalSwipeButton(title: "Unsubscribe", systemImage: "minus.circle") { podcastPendingUnsubscribe = podcast }
                    }
                }
                .listRowInsets(RowLayout.insets)
                .brandListRow()
            }
        }
        .overlay {
            ListStateOverlay(isEmpty: podcasts.isEmpty, loadState: loadState, retry: { Task { await load() } }) {
                EmptyState(
                    title: "No podcasts",
                    systemImage: "mic",
                    description: Text("Subscribe to a podcast and it’ll show up here."),
                    action: EmptyState.Action(label: "Add a Podcast") { isAddingPodcast = true }
                )
            }
        }
        .navigationTitle("Podcasts")
        .brandList()
        .toolbar {
            SortToolbarItem(options: SortOptions.shared.podcasts, sort: sort, rememberKey: Self.sortKey) { sort = $0 }
            ToolbarItem(placement: .primaryAction) {
                Button("Add Podcast", systemImage: "plus") { isAddingPodcast = true }
            }
        }
        .refreshable { await load() }
        .task {
            for await value in app.core.podcasts.podcasts { podcasts = value }
        }
        .task {
            for await value in app.core.overview.recentlyAddedEpisodes { newEpisodes = value }
        }
        .task { await load() }
        .sheet(isPresented: $isAddingPodcast) { AddPodcastSheet() }
        .podcastUnsubscribeConfirmation($podcastPendingUnsubscribe) { podcast in
            PodcastActions(app: app).unsubscribe(podcast)
        }
    }

    private func load() async {
        async let episodes: Void = loadNewEpisodesIfMissing()
        await loadState.load { try await app.core.podcasts.fetchAll() }
        await episodes
    }

    /// New Episodes come from Home's overview, so refreshing it here would reshuffle Home's random picks.
    private func loadNewEpisodesIfMissing() async {
        guard app.core.overview.isEmpty else { return }
        try? await app.core.overview.refresh()
    }
}

private struct PodcastRow: View {
    let podcast: Podcast

    var body: some View {
        MediaRow(title: podcast.title, subtitle: podcast.author, titleLineLimit: 2) {
            Artwork(url: podcast.imageUrl, size: RowLayout.artworkSize, cornerRadius: RowLayout.artworkCornerRadius)
        }
    }
}
