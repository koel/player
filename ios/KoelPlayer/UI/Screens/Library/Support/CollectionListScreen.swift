@preconcurrency import Shared
import SwiftUI

protocol NamedItem {
    var id: String { get }
    var name: String { get }
}

extension Album: NamedItem {}
extension Artist: NamedItem {}

/// A library list the server pages and sorts.
protocol SortedPagedStore {
    associatedtype Item: NamedItem

    var items: SkieSwiftStateFlow<[Item]> { get }
    var hasMore: SkieSwiftStateFlow<KotlinBoolean> { get }
    var sortField: String { get }
    var sortOrder: Shared.SortOrder { get }
    var nameSortField: String { get }

    func loadMore() async throws
    func refresh(sortField: String, sortOrder: Shared.SortOrder?) async throws
}

extension AlbumStore: SortedPagedStore {
    var nameSortField: String { AlbumSortField.shared.NAME }
}

extension ArtistStore: SortedPagedStore {
    var nameSortField: String { ArtistSortField.shared.NAME }
}

/// Albums or Artists: a page at a time, sorted by the server, lettered with a side index when sorted
/// by name. With a `grid`, the Sort menu also switches between it and the rows.
struct CollectionListScreen<Store: SortedPagedStore, Row: View, Grid: View>: View {
    let title: String
    let store: Store
    let sortOptions: [SortOption]
    let sortKey: String
    let layoutKey: String?
    let empty: EmptyState
    @ViewBuilder let row: (Store.Item, SortSetting) -> Row
    @ViewBuilder let grid: ([Store.Item], SortSetting) -> Grid

    @State private var items: [Store.Item] = []
    @State private var hasMore = true
    @State private var sort: SortSetting?
    @State private var loadState = LoadState()
    @State private var layout: CollectionLayout

    init(
        title: String,
        store: Store,
        sortOptions: [SortOption],
        sortKey: String,
        layoutKey: String,
        empty: EmptyState,
        @ViewBuilder row: @escaping (Store.Item, SortSetting) -> Row,
        @ViewBuilder grid: @escaping ([Store.Item], SortSetting) -> Grid
    ) {
        self.title = title
        self.store = store
        self.sortOptions = sortOptions
        self.sortKey = sortKey
        self.layoutKey = layoutKey
        self.empty = empty
        self.row = row
        self.grid = grid
        _layout = State(initialValue: CollectionLayout.remembered(for: layoutKey))
    }

    private var currentSort: SortSetting {
        sort ?? SortSetting.remembered(for: sortKey, default: SortSetting(field: store.sortField, order: store.sortOrder))
    }

    private var isIndexed: Bool {
        SectionIndex.shared.isShown(itemCount: Int32(items.count), isSortedByName: currentSort.field == store.nameSortField)
    }

    private var sections: [IndexedSection<Store.Item>] {
        SectionIndex.shared.sections(items, name: \.name)
    }

    private var nextPageRow: some View {
        NextPageRow(hasMore: hasMore, loadedCount: items.count, loadState: loadState, load: loadMore)
    }

    private var gridView: some View {
        ScrollViewReader { scroller in
            ScrollView {
                grid(items, currentSort)

                nextPageRow
                    .padding()
            }
            .overlay(alignment: .trailing) {
                if isIndexed {
                    let sections = sections
                    AlphabetIndexBar(letters: sections.map(\.letter)) { letter in
                        guard let first = sections.first(where: { $0.letter == letter })?.items.first else { return }
                        scroller.scrollTo(first.id, anchor: .top)
                    }
                }
            }
        }
    }

    private var listView: some View {
        List {
            Group {
                if isIndexed {
                    ForEach(sections) { section in
                        Section {
                            rows(section.items)
                        }
                        .sectionIndexLabel(section.letter)
                    }
                } else {
                    rows(items)
                }

                nextPageRow
            }
            .brandListRow()
        }
    }

    private func rows(_ items: [Store.Item]) -> some View {
        ForEach(items, id: \.id) { item in
            row(item, currentSort)
        }
    }

    var body: some View {
        Group {
            switch layout {
            case .grid: gridView
            case .list: listView
            }
        }
        .navigationTitle(title)
        .brandList()
        .refreshable { await refresh() }
        .toolbar {
            SortToolbarItem(options: sortOptions, sort: currentSort, rememberKey: sortKey, layout: layoutKey == nil ? nil : $layout) { setting in
                sort = setting
                Task { await refresh() }
            }
        }
        .overlay {
            ListStateOverlay(isEmpty: items.isEmpty, loadState: loadState, retry: { Task { await loadMore() } }) {
                empty
            }
        }
        .onChange(of: layout) { _, newLayout in
            if let layoutKey { newLayout.remember(for: layoutKey) }
        }
        .task {
            for await next in store.items { items = next }
        }
        .task {
            for await next in store.hasMore { hasMore = next.boolValue }
        }
        .task {
            if store.items.value.isEmpty { await refresh() }
        }
    }

    private func loadMore() async {
        await loadState.load { try await store.loadMore() }
    }

    private func refresh() async {
        await loadState.refresh(hasItems: !items.isEmpty) {
            try await store.refresh(sortField: currentSort.field, sortOrder: currentSort.order)
        }
    }
}

extension CollectionListScreen where Grid == EmptyView {
    init(
        title: String,
        store: Store,
        sortOptions: [SortOption],
        sortKey: String,
        empty: EmptyState,
        @ViewBuilder row: @escaping (Store.Item, SortSetting) -> Row
    ) {
        self.title = title
        self.store = store
        self.sortOptions = sortOptions
        self.sortKey = sortKey
        self.layoutKey = nil
        self.empty = empty
        self.row = row
        self.grid = { _, _ in EmptyView() }
        _layout = State(initialValue: .list)
    }
}
