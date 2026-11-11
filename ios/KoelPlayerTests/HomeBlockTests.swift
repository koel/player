@testable import KoelPlayer
@preconcurrency import Shared
import Testing

struct HomeBlockTests {
    @Test func sectionsOpenTheirFullList() {
        #expect(HomeBlock.recentlyAddedAlbums.seeAll == .albums)
        #expect(HomeBlock.randomArtists.seeAll == .artists)
        #expect(HomeBlock.leastPlayedSongs.seeAll == .songs)
    }
}
