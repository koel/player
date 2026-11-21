import SwiftUI

/// Sizes every list row shares, so songs, albums, playlists and stations line up.
enum RowLayout {
    static let artworkSize: CGFloat = 44
    static let artworkCornerRadius: CGFloat = 6
    static let artworkTextGap: CGFloat = 12
    /// The folder and file icons of the media browser, which stand in for artwork.
    static let fileIconWidth: CGFloat = 24
    static let verticalInset: CGFloat = 8
    static let horizontalInset: CGFloat = 16
    static let insets = EdgeInsets(top: verticalInset, leading: horizontalInset, bottom: verticalInset, trailing: horizontalInset)
    /// Where a divider under a row starts: past the artwork, in line with the title.
    static let dividerInset = horizontalInset + artworkSize + artworkTextGap
}
