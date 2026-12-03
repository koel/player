@preconcurrency import Shared
import SwiftUI

struct PlayableRow: View {
    enum Style: Equatable {
        /// Artwork, title, artist (or podcast).
        case standard
        /// Track number instead of artwork, album name as the subtitle. For album screens.
        case album
        /// Artwork, album name as the subtitle. For artist screens.
        case artist
        /// No artwork; the episode's date as the subtitle.
        case podcast
        /// Like standard, without Play Next/Last or the Download and More buttons, as in Apple Music's queue.
        case queue
        /// A music file icon and the file's name alone, for libraries without good tags. For the media browser.
        case file(name: String)
    }

    /// Swiping a row out of a list it belongs to, such as Undo Favorite on Favorites.
    struct Removal {
        let title: String
        let systemImage: String
        let action: () -> Void
    }

    let playable: any Playable
    var style = Style.standard
    var removal: Removal?

    @Environment(AppModel.self) private var app

    var body: some View {
        Button {
            app.player.play(playable)
        } label: {
            HStack(spacing: 12) {
                MediaRow(title: title, subtitle: subtitle) {
                    PlayableRowLeading(playable: playable, style: style)
                }

                Spacer(minLength: 0)

                if style != .queue {
                    DownloadButton(playable: playable)
                        .font(.callout)

                    Menu {
                        PlayableMenu(playable: playable)
                    } label: {
                        Image(systemName: "ellipsis")
                            .frame(width: 32, height: 32)
                            .contentShape(.rect)
                    }
                    .foregroundStyle(.secondary)
                    .accessibilityLabel("More")
                }
            }
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .contextMenu {
            PlayableMenu(playable: playable)
        } preview: {
            PlayablePreview(playable: playable)
        }
        .swipeActions(edge: .leading) {
            if style != .queue {
                PlayNextSwipeButton {
                    PlayableActions(app: app).playNext(playable)
                }
            }
        }
        .swipeActions(edge: .trailing) {
            if let removal {
                RemovalSwipeButton(title: removal.title, systemImage: removal.systemImage, action: removal.action)
            }
            if style != .queue {
                PlayLastSwipeButton {
                    PlayableActions(app: app).playLast(playable)
                }
            }
        }
        .listRowInsets(RowLayout.insets)
    }

    private var title: String {
        if case .file(let name) = style { name } else { playable.title }
    }

    private var subtitle: String? {
        switch style {
        case .album, .artist:
            (playable as? Song)?.albumName ?? playable.subtitle
        case .podcast:
            playable.createdAt.iso8601Date?.episodeDateLabel ?? ""
        case .standard, .queue:
            playable.subtitle
        case .file:
            nil
        }
    }
}

/// Its own view, so a change in what's playing redraws only the rows on screen rather than every row in a long list.
private struct PlayableRowLeading: View {
    let playable: any Playable
    let style: PlayableRow.Style

    @Environment(AppModel.self) private var app

    var body: some View {
        switch style {
        case .standard, .artist, .queue:
            Artwork(url: playable.artworkUrl, size: RowLayout.artworkSize, cornerRadius: RowLayout.artworkCornerRadius)
                .nowPlayingOverlay(isCurrent: app.player.isCurrent(playable), isPlaying: app.player.isPlaying(playable), size: RowLayout.artworkSize)
        case .album:
            Group {
                if app.player.isCurrent(playable) {
                    NowPlayingIndicator(isPlaying: app.player.isPlaying(playable))
                } else {
                    Text((playable as? Song).map { $0.track == 0 ? "" : "\($0.track)" } ?? "")
                        .font(.subheadline.monospacedDigit())
                        .foregroundStyle(.secondary)
                }
            }
            .frame(width: 24)
        case .file:
            Group {
                if app.player.isCurrent(playable) {
                    NowPlayingIndicator(isPlaying: app.player.isPlaying(playable))
                } else {
                    Image(systemName: "music.note")
                        .foregroundStyle(.secondary)
                }
            }
            .frame(width: RowLayout.fileIconWidth)
        case .podcast:
            EmptyView()
        }
    }
}

/// Animated bars on the item that is playing, like Apple Music.
struct NowPlayingIndicator: View {
    let isPlaying: Bool

    @Environment(\.brandColor) private var brandColor

    private static let width: CGFloat = 18

    var body: some View {
        TimelineView(.animation(paused: !isPlaying)) { timeline in
            let elapsedMillis = isPlaying ? Int64(timeline.date.timeIntervalSinceReferenceDate * 1000) : 0
            Canvas { context, size in
                let bars = CGFloat(NowPlayingBars.shared.BAR_COUNT)
                let gap = size.width / (bars * NowPlayingBars.shared.BAR_TO_GAP_RATIO + bars - 1)
                let barWidth = gap * NowPlayingBars.shared.BAR_TO_GAP_RATIO
                for bar in 0..<NowPlayingBars.shared.BAR_COUNT {
                    let height = size.height * NowPlayingBars.shared.height(bar: bar, elapsedMillis: elapsedMillis)
                    let barRect = CGRect(x: CGFloat(bar) * (barWidth + gap), y: size.height - height, width: barWidth, height: height)
                    context.fill(Path(barRect), with: .color(brandColor))
                }
            }
        }
        .frame(width: Self.width, height: Self.width * NowPlayingBars.shared.ASPECT_RATIO)
        .accessibilityElement()
        .accessibilityLabel(isPlaying ? "Now playing" : "Paused")
    }
}

/// Shows whether the playable is downloaded, and downloads it with a tap when it is not.
struct DownloadButton: View {
    /// Shared by every state of the button (and the progress ring) so the row doesn't shift as a download goes on.
    static let width: CGFloat = 28
    static let height: CGFloat = 32

    let playable: any Playable

    @Environment(AppModel.self) private var app

    var body: some View {
        if app.isDownloading(playable) {
            DownloadProgressRing(progress: app.downloadProgress.value[playable.id]?.doubleValue) {
                app.core.downloads.remove(playable: playable)
            }
        } else if app.isDownloaded(playable) {
            Image(systemName: "checkmark.circle.fill")
                .foregroundStyle(.downloaded)
                .frame(width: Self.width, height: Self.height)
                .accessibilityLabel("Downloaded")
        } else if !app.isOffline {
            Button {
                PlayableActions(app: app).download(playable)
            } label: {
                Image(systemName: "arrow.down.circle")
                    .frame(width: Self.width, height: Self.height)
                    .contentShape(.rect)
            }
            .buttonStyle(.plain)
            .foregroundStyle(.secondary)
            .accessibilityLabel("Download")
        }
    }
}

struct PlayablePreview: View {
    let playable: any Playable

    var body: some View {
        ContextMenuPreview(title: playable.title, subtitle: "\(playable.subtitle) • \(playable.collectionName)", artworkUrl: playable.artworkUrl)
    }
}

/// A heading over songs outside a `List`, with placeholder rows while they load.
struct PlayableSection: View {
    let title: String
    var destination: Route?
    let playables: [any Playable]
    var style = PlayableRow.Style.standard
    var isLoading = false
    var placeholderCount = 5

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            SectionHeader(title: title, destination: destination)
                .padding(.bottom, SectionHeader.contentGap - RowLayout.verticalInset)

            if isLoading {
                LoadingRowStack(count: placeholderCount)
            }

            PlayableRowStack(playables: playables, style: style)
        }
    }
}

/// Placeholder song rows outside a `List`, spaced like `PlayableRowStack`.
struct LoadingRowStack: View {
    let count: Int

    var body: some View {
        LazyVStack(spacing: 0) {
            LoadingRows(count: count)
                .padding(.horizontal)
                .padding(.vertical, RowLayout.verticalInset)
        }
    }
}

/// Songs or episodes outside a `List`, spaced and divided the same as a list's rows.
struct PlayableRowStack: View {
    let playables: [any Playable]
    var style = PlayableRow.Style.standard

    var body: some View {
        LazyVStack(spacing: 0) {
            ForEach(playables, id: \.id) { playable in
                PlayableRow(playable: playable, style: style)
                    .padding(.horizontal)
                    .padding(.vertical, RowLayout.verticalInset)
                Hairline().padding(.leading, RowLayout.dividerInset)
            }
        }
    }
}
