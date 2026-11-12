@preconcurrency import Shared
import SwiftUI

/// The station's logo, or a radio symbol when it has none.
struct RadioStationLogo: View {
    let station: RadioStation
    let size: CGFloat
    var cornerRadius = RowLayout.artworkCornerRadius

    var body: some View {
        Artwork(url: station.logo, size: size, cornerRadius: cornerRadius, fallbackSymbol: "antenna.radiowaves.left.and.right")
    }
}
