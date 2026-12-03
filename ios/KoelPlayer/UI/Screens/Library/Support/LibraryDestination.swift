import SwiftUI

/// The rows at the top of the Library tab, in Flutter's order.
enum LibraryDestination: CaseIterable, Identifiable {
    case songs
    case favorites
    case playlists
    case artists
    case albums
    case genres
    case podcasts
    case radio
    case downloads
    case mediaBrowser

    var id: Self { self }

    static func visible(supportsPodcasts: Bool, supportsRadio: Bool, usesMediaBrowser: Bool) -> [LibraryDestination] {
        allCases.filter {
            ($0 != .podcasts || supportsPodcasts) && ($0 != .radio || supportsRadio) && ($0 != .mediaBrowser || usesMediaBrowser)
        }
    }

    var title: String {
        switch self {
        case .songs: "Songs"
        case .favorites: "Favorites"
        case .playlists: "Playlists"
        case .artists: "Artists"
        case .albums: "Albums"
        case .genres: "Genres"
        case .podcasts: "Podcasts"
        case .radio: "Radio"
        case .downloads: "Downloaded"
        case .mediaBrowser: MediaBrowserView.rootTitle
        }
    }

    var icon: Image {
        switch self {
        case .songs: Image(systemName: "music.note")
        case .favorites: Image(systemName: "heart")
        case .playlists: Image(systemName: "music.note.list")
        case .artists: Image(systemName: "music.microphone")
        case .albums: Image(systemName: "square.stack")
        case .genres: Image(systemName: "guitars")
        case .podcasts: Image(systemName: "mic")
        case .radio: Image(systemName: "dot.radiowaves.left.and.right")
        case .downloads: Image(systemName: "arrow.down.circle")
        case .mediaBrowser: Image("FolderTree")
        }
    }

    var route: Route {
        switch self {
        case .songs: .songs
        case .favorites: .favorites
        case .playlists: .playlists
        case .artists: .artists
        case .albums: .albums
        case .genres: .genres
        case .podcasts: .podcasts
        case .radio: .radioStations
        case .downloads: .downloads
        case .mediaBrowser: .mediaBrowser(folderId: nil, name: MediaBrowserView.rootTitle)
        }
    }
}
