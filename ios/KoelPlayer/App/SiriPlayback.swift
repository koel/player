import Intents
@preconcurrency import Shared

/// "Hey Siri, play Abbey Road on Koel": Siri hands the request to the app, launching it in the background when it
/// isn't running.
final class PlayMediaIntentHandler: NSObject, INPlayMediaIntentHandling {
    nonisolated func handle(intent: INPlayMediaIntent) async -> INPlayMediaIntentResponse {
        let code = await Self.play(SpokenMedia(intent))
        return INPlayMediaIntentResponse(code: code, userActivity: nil)
    }

    private static func play(_ spoken: SpokenMedia) async -> INPlayMediaIntentResponseCode {
        guard let app = try? await AppModel.readyForShortcut() else { return .failureRequiringAppLaunch }

        let found = try? await app.core.mediaRequests.play(request: spoken.request)
        return found?.boolValue == true ? .success : .failure
    }

    /// Asks once, after logging in, so Siri may hand requests to the app.
    static func requestPermission() {
        #if DEBUG
        if UITestLaunch.isRunning { return }
        #endif
        guard INPreferences.siriAuthorizationStatus() == .notDetermined else { return }
        INPreferences.requestSiriAuthorization { _ in }
    }
}

/// What Siri heard, copied off the intent before leaving its thread.
nonisolated struct SpokenMedia: Sendable {
    let type: INMediaItemType
    let name: String?
    let artist: String?
    let genre: String?
    let shuffle: Bool

    init(_ intent: INPlayMediaIntent) {
        let search = intent.mediaSearch
        let namesOnlyAnAlbum = search?.mediaName == nil && search?.albumName != nil
        type = namesOnlyAnAlbum ? .album : search?.mediaType ?? .unknown
        name = search?.mediaName ?? search?.albumName
        artist = search?.artistName
        genre = search?.genreNames?.first
        shuffle = intent.playShuffled ?? false
    }
}

extension SpokenMedia {
    @MainActor var request: MediaRequest {
        MediaRequest(kind: kind, name: name, artist: artist, genre: genre, shuffle: shuffle)
    }

    @MainActor private var kind: MediaKind {
        switch type {
        case .song: .song
        case .album: .album
        case .artist: .artist
        case .playlist: .playlist
        case .genre: .genre
        case .radioStation, .station: .radioStation
        case .podcastShow, .podcastEpisode, .podcastPlaylist, .podcastStation: .podcast
        default: .any
        }
    }
}
