package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import phanan.koel.app.ui.components.AlphabetIndexBarWidth
import phanan.koel.app.ui.components.CollectionLayout
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.LoadMore
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.components.SideIndex
import phanan.koel.app.ui.components.SortMenu
import phanan.koel.app.ui.components.SortSetting
import phanan.koel.app.ui.components.rememberCollectionLayout
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.components.rememberSortSetting
import phanan.koel.shared.models.Album
import phanan.koel.shared.models.AlbumSortField
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.ArtistSortField
import phanan.koel.shared.models.SortOption
import phanan.koel.shared.stores.AlbumStore
import phanan.koel.shared.stores.ArtistStore
import phanan.koel.shared.ui.SectionIndex

/** A library list the server pages and sorts. */
class SortedPagedStore<T>(
    val items: StateFlow<List<T>>,
    val hasMore: StateFlow<Boolean>,
    val nameSortField: String,
    val id: (T) -> String,
    val name: (T) -> String,
    val loadedSort: () -> SortSetting,
    val refresh: suspend (SortSetting) -> Unit,
    val loadMore: suspend () -> Unit,
)

fun AlbumStore.sortedPaged() = SortedPagedStore<Album>(
    items, hasMore, AlbumSortField.NAME, { it.id }, { it.name },
    loadedSort = { SortSetting(sortField, sortOrder) },
    refresh = { refresh(it.field, it.order) },
    loadMore = { loadMore() },
)

fun ArtistStore.sortedPaged() = SortedPagedStore<Artist>(
    items, hasMore, ArtistSortField.NAME, { it.id }, { it.name },
    loadedSort = { SortSetting(sortField, sortOrder) },
    refresh = { refresh(it.field, it.order) },
    loadMore = { loadMore() },
)

/**
 * Albums or Artists: a page at a time, sorted by the server, with a side letter index when sorted
 * by name. With a [card], the sort menu also switches between a grid of them and the rows; the
 * layout is remembered under [sortKey] too.
 */
@Composable
fun <T> CollectionListScreen(
    title: String,
    store: SortedPagedStore<T>,
    sortOptions: List<SortOption>,
    sortKey: String,
    empty: EmptyState,
    card: (@Composable (item: T, sort: SortSetting) -> Unit)? = null,
    row: @Composable (item: T, sort: SortSetting, modifier: Modifier) -> Unit,
) {
    val items by store.items.collectAsStateWithLifecycle()
    val hasMore by store.hasMore.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var sort by rememberSortSetting(sortKey, store.loadedSort())
    val loading = rememberLoading { forceRefresh ->
        if (sort.needsFirstPage(store.loadedSort(), store.items.value.isEmpty(), forceRefresh)) store.refresh(sort)
    }
    val layoutState = if (card != null) rememberCollectionLayout(sortKey) else null
    val isIndexed = SectionIndex.isShown(items.size, sort.field == store.nameSortField)

    RefreshableListScaffold(
        title = title,
        loading = loading,
        isEmpty = items.isEmpty(),
        placeholder = { ListPlaceholder(loading, empty.title, empty.icon) },
        actions = {
            SortMenu(sortOptions, sort, layout = layoutState?.value, onLayoutChange = { layoutState?.value = it }) { new ->
                sort = new
                scope.launch { loading.run { store.refresh(new) } }
            }
        },
    ) { topPadding ->
        if (card != null && layoutState?.value == CollectionLayout.Grid) {
            CollectionGrid(store, items, hasMore, isIndexed, topPadding) { card(it, sort) }
        } else {
            CollectionList(store, items, hasMore, isIndexed, topPadding) { item, modifier -> row(item, sort, modifier) }
        }
    }
}

@Composable
private fun <T> BoxScope.CollectionGrid(
    store: SortedPagedStore<T>,
    items: List<T>,
    hasMore: Boolean,
    isIndexed: Boolean,
    topPadding: Dp,
    card: @Composable (T) -> Unit,
) {
    val gridState = rememberLazyGridState()
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(AlbumGrid.minimumCardWidth),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp + if (isIndexed) AlphabetIndexBarWidth else 0.dp,
            top = topPadding + 8.dp,
            bottom = ScreenBottomPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(AlbumGrid.spacing),
        verticalArrangement = Arrangement.spacedBy(AlbumGrid.rowSpacing),
    ) {
        items(items, key = store.id) { card(it) }
        if (hasMore) {
            item(key = "load-more", span = { GridItemSpan(maxLineSpan) }) {
                LoadMore(items.size) { store.loadMore() }
            }
        }
    }
    if (isIndexed) SideIndex(items, store.name) { gridState.scrollToItem(it) }
}

@Composable
private fun <T> BoxScope.CollectionList(
    store: SortedPagedStore<T>,
    items: List<T>,
    hasMore: Boolean,
    isIndexed: Boolean,
    topPadding: Dp,
    row: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    val listState = rememberLazyListState()
    LazyColumn(state = listState, contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
        items(items, key = store.id) { row(it, Modifier.padding(end = if (isIndexed) AlphabetIndexBarWidth else 0.dp)) }
        if (hasMore) {
            item(key = "load-more") { LoadMore(items.size) { store.loadMore() } }
        }
    }
    if (isIndexed) SideIndex(items, store.name) { listState.scrollToItem(it) }
}
