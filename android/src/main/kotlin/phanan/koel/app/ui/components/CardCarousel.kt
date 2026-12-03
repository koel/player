package phanan.koel.app.ui.components

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A titled, horizontally scrolling row that snaps to its cards, like the shelves on Home. */
@Composable
fun <T> CardCarousel(
    title: String,
    items: List<T>,
    key: (T) -> Any,
    onShowAll: (() -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return
    val listState = rememberLazyListState()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SectionContentGap)) {
        SectionTitle(title, onShowAll = onShowAll)
        LazyRow(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Start),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(items, key = key) { content(it) }
        }
    }
}
