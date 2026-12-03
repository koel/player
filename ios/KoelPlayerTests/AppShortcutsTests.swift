@testable import KoelPlayer
import Testing

struct AppShortcutsTests {
    private let playlists = [
        PlaylistEntity(id: "1", name: "Road Trip"),
        PlaylistEntity(id: "2", name: "Café Nights"),
        PlaylistEntity(id: "3", name: "Workout"),
    ]

    @Test func findsAPlaylistByPartOfItsNameInAnyCase() {
        #expect(PlaylistQuery.named(" road ", in: playlists).map(\.id) == ["1"])
    }

    @Test func ignoresAccentsLikeSiriDoes() {
        #expect(PlaylistQuery.named("cafe", in: playlists).map(\.id) == ["2"])
    }

    @Test func findsNothingForAnUnknownName() {
        #expect(PlaylistQuery.named("Jazz", in: playlists).isEmpty)
    }
}
