import SwiftUI

/// A running download: the ring fills as it arrives (or spins while the size is unknown), and tapping the stop square cancels it.
struct DownloadProgressRing: View {
    let progress: Double?
    let cancel: () -> Void

    @Environment(\.brandColor) private var brandColor
    @State private var isSpinning = false

    private static let lineWidth: CGFloat = 1.5

    var body: some View {
        Button(action: cancel) {
            Image(systemName: "circle").hidden().overlay {
                ring.padding(Self.lineWidth / 2)
            }
            .frame(width: DownloadButton.width, height: DownloadButton.height)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .onAppear { isSpinning = true }
        .accessibilityLabel("Cancel Download")
        .accessibilityValue(progress.map { "\(Int($0 * 100))%" } ?? "Downloading")
    }

    /// Drawn over the Download button's circle so the two are the same size and the row doesn't jump.
    private var ring: some View {
        ZStack {
            Circle()
                .stroke(.secondary.opacity(0.4), lineWidth: Self.lineWidth)
            Circle()
                .trim(from: 0, to: progress ?? 0.25)
                .stroke(brandColor, style: StrokeStyle(lineWidth: Self.lineWidth, lineCap: .round))
                .rotationEffect(.degrees(-90 + (progress == nil && isSpinning ? 360 : 0)))
                .animation(progress == nil ? .linear(duration: 1).repeatForever(autoreverses: false) : .default, value: isSpinning)
                .animation(.default, value: progress)
            GeometryReader { proxy in
                let side = proxy.size.width / 3
                RoundedRectangle(cornerRadius: side / 4)
                    .fill(brandColor)
                    .frame(width: side, height: side)
                    .position(x: proxy.size.width / 2, y: proxy.size.height / 2)
            }
        }
    }
}
