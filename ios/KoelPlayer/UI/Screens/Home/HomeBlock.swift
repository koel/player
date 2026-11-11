@preconcurrency import Shared

extension HomeBlock {
    /// The full list a section's header opens.
    var seeAll: Route {
        switch self {
        case .recentlyAddedAlbums, .mostPlayedAlbums, .randomAlbums: .albums
        case .mostPlayedArtists, .recentlyAddedArtists, .randomArtists: .artists
        default: .songs
        }
    }
}
