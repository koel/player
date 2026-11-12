@preconcurrency import Shared
import SwiftUI

/// How a list of songs can be sorted on the device, remembered under `key`.
struct ListSort {
    let options: [SortOption]
    let key: String
    let fallback: SortSetting
}

/// Whether a list has nothing to show yet or failed to load, and how to try again.
struct ListLoading {
    var isPending = false
    var hasFailed = false
    var retry: () -> Void = {}
}

extension ListLoading {
    init(_ loadState: LoadState, retry: @escaping () -> Void) {
        self.init(isPending: loadState.isPending, hasFailed: loadState.hasFailed, retry: retry)
    }
}

/// A titled screen of songs with a filter, Play and Shuffle on top, and loading, empty and failed
/// states. `refresh` adds pull to refresh; `actions` go after the Sort button.
struct PlayableListScreen<Empty: View, Actions: ToolbarContent>: View {
    let title: String
    let playables: [any Playable]
    let empty: Empty
    let loading: ListLoading
    let refresh: (() async -> Void)?
    let sort: ListSort?
    let removal: ((any Playable) -> PlayableRow.Removal)?
    let style: PlayableRow.Style
    let isFilterable: Bool
    let isLargeTitle: Bool
    let actions: ((_ isEmpty: Bool) -> Actions)?

    @State private var query = ""
    @State private var chosenSort: SortSetting?

    init(
        title: String,
        playables: [any Playable],
        empty: Empty,
        loading: ListLoading = ListLoading(),
        refresh: (() async -> Void)? = nil,
        sort: ListSort? = nil,
        removal: ((any Playable) -> PlayableRow.Removal)? = nil,
        style: PlayableRow.Style = .standard,
        isFilterable: Bool = true,
        isLargeTitle: Bool = true,
        @ToolbarContentBuilder actions: @escaping (_ isEmpty: Bool) -> Actions
    ) {
        self.title = title
        self.playables = playables
        self.empty = empty
        self.loading = loading
        self.refresh = refresh
        self.sort = sort
        self.removal = removal
        self.style = style
        self.isFilterable = isFilterable
        self.isLargeTitle = isLargeTitle
        self.actions = actions
    }

    private var currentSort: SortSetting? {
        chosenSort ?? sort.map { SortSetting.remembered(for: $0.key, among: $0.options, default: $0.fallback) }
    }

    private var displayed: [any Playable] {
        let sorted = currentSort.map { SortingKt.sorted(playables, field: $0.field, order: $0.order) } ?? playables
        return SortingKt.filtered(sorted, keywords: query)
    }

    var body: some View {
        let displayed = displayed

        List {
            Group {
                if isFilterable, playables.isEmpty, loading.isPending {
                    LoadingRows()
                }

                if !displayed.isEmpty {
                    PlayShuffleButtons(playables: displayed)
                }

                PlayableListContent(
                    playables: displayed,
                    style: style,
                    isSortedByTitle: currentSort?.field == PlayableSortField.shared.TITLE,
                    removal: removal
                )
            }
            .brandListRow()
        }
        .navigationTitle(title)
        .brandList()
        .navigationBarTitleDisplayMode(isLargeTitle ? .automatic : .inline)
        .filterable(
            text: $query,
            matchesNothing: !playables.isEmpty && displayed.isEmpty,
            isShown: isFilterable && (!playables.isEmpty || loading.isPending)
        )
        .refreshable(ifAvailable: refresh)
        .toolbar {
            if let sort, let currentSort, !playables.isEmpty {
                SortToolbarItem(options: sort.options, sort: currentSort, rememberKey: sort.key) { chosenSort = $0 }
            }
            if let actions {
                actions(playables.isEmpty)
            }
        }
        .overlay {
            ListStateOverlay(
                isEmpty: playables.isEmpty,
                isLoading: loading.isPending,
                hasFailed: loading.hasFailed,
                showsSpinner: !isFilterable,
                retry: loading.retry
            ) {
                empty
            }
        }
    }
}

extension PlayableListScreen where Actions == Never {
    init(
        title: String,
        playables: [any Playable],
        empty: Empty,
        loading: ListLoading = ListLoading(),
        refresh: (() async -> Void)? = nil,
        sort: ListSort? = nil,
        removal: ((any Playable) -> PlayableRow.Removal)? = nil,
        style: PlayableRow.Style = .standard,
        isFilterable: Bool = true,
        isLargeTitle: Bool = true
    ) {
        self.title = title
        self.playables = playables
        self.empty = empty
        self.loading = loading
        self.refresh = refresh
        self.sort = sort
        self.removal = removal
        self.style = style
        self.isFilterable = isFilterable
        self.isLargeTitle = isLargeTitle
        self.actions = nil
    }
}

private extension View {
    @ViewBuilder
    func refreshable(ifAvailable refresh: (() async -> Void)?) -> some View {
        if let refresh {
            refreshable { await refresh() }
        } else {
            self
        }
    }
}
