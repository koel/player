@preconcurrency import Shared
import SwiftUI

/// Songs and episodes each keep their own speed.
struct PlaybackSpeedMenu: View {
    let playable: any Playable
    let speed: Double
    let settings: PlaybackSettingsStore

    var body: some View {
        Menu {
            Picker("Playback speed", selection: Binding(get: { speed }, set: { settings.setPlaybackSpeed(playable: playable, speed: $0) })) {
                ForEach(PlaybackSpeed.shared.choices.map(\.doubleValue), id: \.self) { choice in
                    Text(PlaybackSpeed.shared.label(speed: choice)).tag(choice)
                }
            }
        } label: {
            Text(PlaybackSpeed.shared.label(speed: speed))
                .font(.subheadline.weight(.semibold).monospacedDigit())
        }
        .accessibilityLabel("Playback speed")
        .accessibilityValue(PlaybackSpeed.shared.label(speed: speed))
    }
}
