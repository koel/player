@preconcurrency import Shared
import SwiftUI

/// Every song by an artist, sortable and filterable; the artist page's "Top Songs" leads here.
struct ArtistSongsView: View {
    let artistId: String

    @Environment(AppModel.self) private var app
    @State private var artist: Artist?
    @State private var songs: [any Playable] = []
    @State private var loadState = LoadState()

    var body: some View {
        PlayableListScreen(
            title: artist?.name ?? "Songs",
            playables: songs,
            empty: EmptyState.noSongs,
            loading: ListLoading(loadState) { Task { await load() } },
            refresh: { await load(forceRefresh: true) },
            sort: ListSort(options: SortOptions.shared.artistSongs, key: "artist.sort", fallback: SortSetting(field: PlayableSortField.shared.TITLE, order: .asc)),
            style: .artist,
            isLargeTitle: false
        )
        .collect(app.core.artists.observe(id: artistId), id: artistId) { artist = $0 }
        .collect(app.core.playables.artistSongs(artistId: artistId), id: artistId) { songs = $0 }
        .task(id: artistId) { await load() }
    }

    private func load(forceRefresh: Bool = false) async {
        await loadState.load {
            _ = try await app.core.playables.fetchForArtist(artistId: artistId, forceRefresh: forceRefresh)
        }
    }
}
