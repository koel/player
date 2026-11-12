@preconcurrency import Shared
/// Playable actions with the user feedback Flutter showed, shared by menus, swipes and buttons.
struct PlayableActions {
    let app: AppModel

    func goTo(_ link: any PlayableLink) {
        switch onEnum(of: link) {
        case .album(let album): app.open(.album(id: album.id))
        case .artist(let artist): app.open(.artist(id: artist.id))
        case .podcast(let podcast): app.open(.podcast(id: podcast.id))
        }
    }

    func playNext(_ playable: any Playable) {
        app.player.playNext(playable)
        showQueuedNext()
    }

    func playNext(_ playables: [any Playable]) {
        guard !playables.isEmpty else { return }
        app.player.playNext(playables)
        showQueuedNext()
    }

    func playLast(_ playable: any Playable) {
        app.player.playLast(playable)
        showQueuedLast()
    }

    /// Queues a whole album, artist or playlist at the end, as the Flutter swipe gesture did.
    func playLast(_ playables: [any Playable]) {
        guard !playables.isEmpty else { return }
        app.player.playLast(playables)
        showQueuedLast()
    }

    func removeFromQueue(_ playable: any Playable) {
        app.player.removeFromQueue(playable)
        app.toasts.show("Removed", message: "Removed from queue.", systemImage: "text.badge.minus")
    }

    private func showQueuedNext() {
        app.toasts.show("Queued", message: "To be played next.", systemImage: "arrow.right.circle.fill")
    }

    private func showQueuedLast() {
        app.toasts.show("Queued", message: "Queued to bottom.", systemImage: "arrow.down.right.circle.fill")
    }

    func toggleFavorite(_ playable: any Playable) {
        Task {
            do {
                try await app.core.favorites.toggle(playable: playable)
            } catch {
                app.toasts.showError()
            }
        }
    }

    func download(_ playable: any Playable) {
        Task {
            do {
                try await app.core.downloads.download(playable: playable)
            } catch {
                app.toasts.showError("Download failed")
            }
        }
    }
}
