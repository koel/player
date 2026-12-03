@preconcurrency import Shared
import SwiftUI

/// The SaaS mixes picked from analyzed songs; a tile replaces the queue with a fresh pick.
struct MoodMixSection: View {
    static let title = "Mood Mixes"
    static let notEnoughSongs = "Not enough analyzed songs for this mood yet."

    @Environment(AppModel.self) private var app

    private let columns = [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)]

    var body: some View {
        if app.core.session.usesMoodMixes, !app.isOffline {
            VStack(alignment: .leading, spacing: SectionHeader.contentGap) {
                SectionHeader(title: Self.title)
                LazyVGrid(columns: columns, spacing: 12) {
                    ForEach(MoodMix.allCases, id: \.self) { MoodMixTile(mix: $0) }
                }
                .padding(.horizontal)
            }
        }
    }
}

private struct MoodMixTile: View {
    let mix: MoodMix

    @Environment(AppModel.self) private var app
    @Environment(\.brandColor) private var brandColor
    @State private var isLoading = false

    var body: some View {
        Button(action: play) {
            VStack(alignment: .leading) {
                Image(systemName: mix.systemImage)
                    .font(.title2)
                    .opacity(0.85)
                Spacer()
                Text(mix.title)
                    .font(.headline)
            }
            .frame(maxWidth: .infinity, minHeight: 112, alignment: .leading)
            .padding()
            .overlay(alignment: .bottomTrailing) {
                Image(systemName: "play.fill")
                    .font(.footnote)
                    .frame(width: 36, height: 36)
                    .background(brandColor, in: .circle)
                    .padding(12)
            }
            .foregroundStyle(.white)
            .background(mix.color, in: .rect(cornerRadius: 12))
        }
        .buttonStyle(.plain)
        .disabled(isLoading)
        .opacity(isLoading ? 0.6 : 1)
        .accessibilityLabel("Play the \(mix.title) mix")
    }

    private func play() {
        isLoading = true
        Task {
            defer { isLoading = false }
            do {
                let songs = try await app.core.moodMixes.fetchSongs(mix: mix)
                if songs.isEmpty {
                    app.toasts.show(MoodMixSection.notEnoughSongs, systemImage: "info.circle")
                } else {
                    app.player.play(songs)
                }
            } catch {
                app.toasts.showError()
            }
        }
    }
}

private extension MoodMix {
    var systemImage: String {
        switch self {
        case .chill: "water.waves"
        case .feelGood: "sun.max.fill"
        case .energy: "bolt.fill"
        case .romance: "heart.fill"
        case .sad: "cloud.rain.fill"
        case .intense: "flame.fill"
        }
    }

    var color: Color {
        Color(red: Double((rgb >> 16) & 0xFF) / 255, green: Double((rgb >> 8) & 0xFF) / 255, blue: Double(rgb & 0xFF) / 255)
    }
}
