@preconcurrency import Shared
import SwiftUI

/// The actions for one song or episode, used by context menus and "…" buttons alike.
struct PlayableMenu: View {
    let playable: any Playable

    @Environment(AppModel.self) private var app

    var body: some View {
        let isCurrent = app.player.isCurrent(playable)

        ControlGroup {
            if app.serverActions.offersLibraryChanges {
                Button(
                    playable.favorite ? "Undo Favorite" : "Favorite",
                    systemImage: playable.favorite ? "heart.slash" : "heart"
                ) {
                    PlayableActions(app: app).toggleFavorite(playable)
                }
            }

            Button("Details", systemImage: "text.quote") {
                app.sheet = .details(playable)
            }

            if app.isDownloaded(playable) {
                Button("Remove Download", systemImage: "arrow.down.circle.dotted", role: .destructive) {
                    app.core.downloads.remove(playable: playable)
                }
            } else if app.serverActions.offersServerLookups {
                Button("Download", systemImage: "arrow.down.circle") {
                    PlayableActions(app: app).download(playable)
                }
                .disabled(app.isDownloading(playable))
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
            if app.serverActions.offersServerLookups {
                if let album = playable.albumLink {
                    goToButton(album)
                }
                goToButton(playable.creatorLink)
            }
            if app.serverActions.offersLibraryChanges {
                Button("Add to a Playlist…", systemImage: "text.badge.plus") {
                    app.sheet = .addToPlaylist([playable])
                }
            }
        }
    }

    private func goToButton(_ link: any PlayableLink) -> some View {
        Button(link.goToLabel, systemImage: systemImage(of: link)) {
            PlayableActions(app: app).goTo(link)
        }
    }

    private func systemImage(of link: any PlayableLink) -> String {
        switch onEnum(of: link) {
        case .album: "square.stack"
        case .artist: "music.microphone"
        case .podcast: "mic"
        }
    }
}
