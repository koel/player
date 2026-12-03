@preconcurrency import Shared
import SwiftUI

/// Play, shuffle and queue a whole album, artist or folder from a menu, fetching its songs first.
struct CollectionQueueActions {
    let app: AppModel
    let fetchSongs: () async throws -> [any Playable]

    static func album(_ album: Album, app: AppModel) -> Self {
        Self(app: app) { try await app.core.playables.fetchForAlbum(albumId: album.id) }
    }

    static func artist(_ artist: Artist, app: AppModel) -> Self {
        Self(app: app) { try await app.core.playables.fetchForArtist(artistId: artist.id) }
    }

    static func folder(_ folder: Folder, app: AppModel) -> Self {
        Self(app: app) { try await app.core.mediaBrowser.fetchSongsUnder(folder: folder) }
    }

    func play(shuffled: Bool = false) {
        withSongs { songs in app.player.play(songs, shuffled: shuffled) }
    }

    func playNext() {
        withSongs { songs in PlayableActions(app: app).playNext(songs) }
    }

    func playLast() {
        withSongs { songs in PlayableActions(app: app).playLast(songs) }
    }

    private func withSongs(_ action: @escaping ([any Playable]) -> Void) {
        Task {
            do {
                let songs = try await fetchSongs()
                guard !songs.isEmpty else { return }
                action(songs)
            } catch {
                app.toasts.showError()
            }
        }
    }
}

/// Play, Shuffle, Play Next and Play Last for an album's, artist's or folder's menu.
struct CollectionQueueMenuSection: View {
    let queue: CollectionQueueActions

    var body: some View {
        Section {
            Button("Play", systemImage: "play") { queue.play() }
            Button("Shuffle", systemImage: "shuffle") { queue.play(shuffled: true) }
            PlayNextButton(action: queue.playNext)
            PlayLastButton(action: queue.playLast)
        }
    }
}
