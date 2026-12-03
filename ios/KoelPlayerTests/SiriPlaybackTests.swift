import Intents
@testable import KoelPlayer
@preconcurrency import Shared
import Testing

@MainActor
struct SiriPlaybackTests {
    private func request(_ search: INMediaSearch?, shuffled: Bool? = nil) -> MediaRequest {
        let intent = INPlayMediaIntent(
            mediaItems: nil, mediaContainer: nil, playShuffled: shuffled, playbackRepeatMode: .unknown,
            resumePlayback: nil, playbackQueueLocation: .unknown, playbackSpeed: nil, mediaSearch: search
        )
        return SpokenMedia(intent).request
    }

    @Test func anAlbumKeepsItsKindAndArtist() {
        let spoken = request(INMediaSearch(mediaType: .album, mediaName: "Abbey Road", artistName: "The Beatles"))

        #expect(spoken == MediaRequest(kind: .album, name: "Abbey Road", artist: "The Beatles", genre: nil, shuffle: false))
    }

    @Test func anUnsaidKindAsksForAnything() {
        #expect(request(INMediaSearch(mediaType: .unknown, mediaName: "Radiohead")).kind == .any)
    }

    @Test func radioAndPodcastsKeepTheirKinds() {
        #expect(request(INMediaSearch(mediaType: .radioStation, mediaName: "Jazz FM")).kind == .radioStation)
        #expect(request(INMediaSearch(mediaType: .podcastShow, mediaName: "The Daily")).kind == .podcast)
    }

    @Test func namingOnlyAnAlbumAsksForTheAlbum() {
        let spoken = request(INMediaSearch(mediaType: .unknown, albumName: "OK Computer"))

        #expect(spoken.kind == .album)
        #expect(spoken.name == "OK Computer")
    }

    @Test func aGenreAndShuffleComeAlong() {
        let spoken = request(INMediaSearch(mediaType: .music, genreNames: ["Jazz", "Swing"]), shuffled: true)

        #expect(spoken.genre == "Jazz")
        #expect(spoken.shuffle)
    }

    @Test func noSearchNamesNothing() {
        #expect(request(nil) == MediaRequest(kind: .any, name: nil, artist: nil, genre: nil, shuffle: false))
    }
}
