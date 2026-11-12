@preconcurrency import Shared
import SwiftUI

/// The actions for one song or episode, used by context menus and "…" buttons alike.
struct PlayableMenu: View {
    let playable: any Playable

    @Environment(AppModel.self) private var app

    var body: some View {
        let isCurrent = app.player.isCurrent(playable)

        ControlGroup {
            Button(
                playable.favorite ? "Undo Favorite" : "Favorite",
                systemImage: playable.favorite ? "heart.slash" : "heart"
            ) {
                PlayableActions(app: app).toggleFavorite(playable)
            }
            .disabled(app.isOffline)

            Button("Details", systemImage: "text.quote") {
                app.sheet = .details(playable)
            }

            if app.isDownloaded(playable) {
                Button("Remove Download", systemImage: "arrow.down.circle.dotted", role: .destructive) {
                    app.core.downloads.remove(playable: playable)
                }
            } else {
                Button("Download", systemImage: "arrow.down.circle") {
                    PlayableActions(app: app).download(playable)
                }
                .disabled(app.isOffline || app.isDownloading(playable))
            }
        }

        Section {
            if !isCurrent {
                PlayNextButton { PlayableActions(app: app).playNext(playable) }
                PlayLastButton { PlayableActions(app: app).playLast(playable) }
            }
            if app.player.isQueued(playable) {
                Button("Remove from Queue", systemImage: "minus.circle") {
                    PlayableActions(app: app).removeFromQueue(playable)
                }
            }
        }

        Section {
            if let song = playable as? Song {
                Button("Go to Album", systemImage: "square.stack") {
                    app.open(.album(id: song.albumId))
                }
                .disabled(app.isOffline)
                Button("Go to Artist", systemImage: "music.microphone") {
                    app.open(.artist(id: song.artistId))
                }
                .disabled(app.isOffline)
            }
            if let episode = playable as? Episode {
                Button("Go to Podcast", systemImage: "mic") {
                    app.open(.podcast(id: episode.podcastId))
                }
                .disabled(app.isOffline)
            }
            Button("Add to a Playlist…", systemImage: "text.badge.plus") {
                app.sheet = .addToPlaylist([playable])
            }
            .disabled(app.isOffline)
        }
    }
}
