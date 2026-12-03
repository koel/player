import SwiftUI

/// Square artwork with two lines below, for album/artist/podcast grids and carousels.
struct ArtworkCard: View {
    let artworkUrl: String?
    let title: String
    var subtitle: String?
    var size: CGFloat = 160
    var isCircular = false

    var body: some View {
        VStack(alignment: isCircular ? .center : .leading, spacing: 6) {
            Artwork(url: artworkUrl, size: size, cornerRadius: 10, isCircle: isCircular)
            VStack(alignment: isCircular ? .center : .leading, spacing: 1) {
                Text(title)
                    .font(.subheadline)
                    .lineLimit(1)
                if let subtitle {
                    Text(subtitle)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
            }
            .frame(width: size, alignment: isCircular ? .center : .leading)
        }
        .contentShape(.rect)
    }
}
