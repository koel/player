@preconcurrency import Shared
import SwiftUI

struct PlayShuffleButtons: View {
    let playables: [any Playable]

    @Environment(AppModel.self) private var app

    var body: some View {
        PlayShuffleRow(isDisabled: playables.isEmpty) {
            app.player.play(playables)
        } shuffle: {
            app.player.play(playables, shuffled: true)
        }
    }
}

/// Play and Shuffle above a list's songs, spaced the same on every screen.
struct PlayShuffleRow: View {
    let isDisabled: Bool
    let play: () -> Void
    let shuffle: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: play) {
                Label("Play", systemImage: "play.fill").frame(maxWidth: .infinity)
            }
            Button(action: shuffle) {
                Label("Shuffle", systemImage: "shuffle").frame(maxWidth: .infinity)
            }
        }
        .buttonStyle(.glass)
        .controlSize(.large)
        .disabled(isDisabled)
        .padding(.horizontal)
        .listRowInsets(SectionHeader.listRowInsets(top: 8))
        .listRowSeparator(.hidden)
    }
}
