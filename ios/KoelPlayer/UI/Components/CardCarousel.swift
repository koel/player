@preconcurrency import Shared
import SwiftUI

/// A titled, horizontally scrolling row of cards, like Apple Music's shelves.
struct CardCarousel<Cards: View>: View {
    let title: String
    var seeAll: Route?
    @ViewBuilder var cards: () -> Cards

    var body: some View {
        VStack(alignment: .leading, spacing: SectionHeader.contentGap) {
            SectionHeader(title: title, destination: seeAll)

            ScrollView(.horizontal) {
                LazyHStack(alignment: .top, spacing: 16) {
                    cards()
                }
                .scrollTargetLayout()
            }
            .contentMargins(.horizontal, 16, for: .scrollContent)
            .scrollTargetBehavior(.viewAligned(limitBehavior: .never))
            .scrollIndicators(.hidden)
        }
    }
}

enum CarouselCardSize {
    static let standard: CGFloat = 144
}
