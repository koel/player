import AppIntents
@preconcurrency import Shared

/// Ready-made phrases for Siri, Spotlight, the Shortcuts app and the Action button. Free-form "play …" requests go
/// through `PlayMediaIntentHandler` instead.
struct KoelAppShortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: PlayPlaylistIntent(),
            phrases: ["Play \(\.$playlist) in \(.applicationName)", "Play my \(\.$playlist) playlist in \(.applicationName)"],
            shortTitle: "Play Playlist",
            systemImageName: "music.note.list"
        )
        AppShortcut(
            intent: PlayFavoritesIntent(),
            phrases: ["Play my favorites in \(.applicationName)", "Play my liked songs in \(.applicationName)"],
            shortTitle: "Play Favorites",
            systemImageName: "heart.fill"
        )
        AppShortcut(
            intent: ShuffleLibraryIntent(),
            phrases: ["Shuffle my library in \(.applicationName)", "Shuffle \(.applicationName)"],
            shortTitle: "Shuffle Library",
            systemImageName: "shuffle"
        )
        AppShortcut(
            intent: ResumePlaybackIntent(),
            phrases: ["Resume \(.applicationName)", "Continue playing in \(.applicationName)"],
            shortTitle: "Resume",
            systemImageName: "play.fill"
        )
    }

    /// Siri learns playlist names only when told they changed.
    @MainActor static func followPlaylists(of app: AppModel) async {
        for await _ in app.core.playlists.playlists {
            updateAppShortcutParameters()
        }
    }
}

struct PlayPlaylistIntent: AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Play Playlist"

    @Parameter(title: "Playlist")
    var playlist: PlaylistEntity

    @MainActor func perform() async throws -> some IntentResult {
        let app = try await AppModel.readyForShortcut()
        app.player.play(try await app.core.playables.fetchForPlaylist(playlistId: playlist.id))
        return .result()
    }
}

struct PlayFavoritesIntent: AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Play Favorites"

    @MainActor func perform() async throws -> some IntentResult {
        let app = try await AppModel.readyForShortcut()
        app.player.play(try await app.core.favorites.fetch())
        return .result()
    }
}

struct ShuffleLibraryIntent: AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Shuffle Library"

    @MainActor func perform() async throws -> some IntentResult {
        let app = try await AppModel.readyForShortcut()
        app.player.play(try await app.core.playables.fetchRandom(), shuffled: true)
        return .result()
    }
}

struct ResumePlaybackIntent: AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Resume"

    @MainActor func perform() async throws -> some IntentResult {
        let app = try await AppModel.readyForShortcut()
        _ = try await app.core.mediaRequests.play(request: MediaRequest(kind: .any, name: nil, artist: nil, genre: nil, shuffle: false))
        return .result()
    }
}

struct PlaylistEntity: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "Playlist"
    static let defaultQuery = PlaylistQuery()

    let id: String
    let name: String

    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)") }
}

extension PlaylistEntity {
    init(_ playlist: Playlist) {
        self.init(id: playlist.id, name: playlist.name)
    }
}

struct PlaylistQuery: EntityStringQuery {
    func entities(for identifiers: [String]) async throws -> [PlaylistEntity] {
        try await Self.playlists().filter { identifiers.contains($0.id) }
    }

    func entities(matching string: String) async throws -> [PlaylistEntity] {
        Self.named(string, in: try await Self.playlists())
    }

    func suggestedEntities() async throws -> [PlaylistEntity] {
        try await Self.playlists()
    }

    static func named(_ text: String, in playlists: [PlaylistEntity]) -> [PlaylistEntity] {
        let wanted = text.trimmingCharacters(in: .whitespaces)
        return playlists.filter { $0.name.localizedStandardContains(wanted) }
    }

    @MainActor private static func playlists() async throws -> [PlaylistEntity] {
        let app = try await AppModel.readyForShortcut()
        return app.core.playlists.playlists.value.map(PlaylistEntity.init)
    }
}

enum ShortcutError: Error, CustomLocalizedStringResourceConvertible {
    case loggedOut

    var localizedStringResource: LocalizedStringResource { "Open Koel Player and log in first." }
}

extension AppModel {
    /// Starts the app without a screen when a shortcut wakes it, and stops shortcuts while logged out.
    static func readyForShortcut() async throws -> AppModel {
        let app = AppModel.shared
        await app.launchWithoutScreen()
        guard app.phase != .login else { throw ShortcutError.loggedOut }
        return app
    }
}
