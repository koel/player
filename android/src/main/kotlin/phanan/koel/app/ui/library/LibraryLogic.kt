package phanan.koel.app.ui.library

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The Albums screen's card grid, for places that can't use a lazy grid. */
object AlbumGrid {
    val minimumCardWidth = 150.dp
    val spacing = 16.dp
    val rowSpacing = 20.dp

    fun columnCount(availableWidth: Dp): Int = maxOf(1, ((availableWidth + spacing) / (minimumCardWidth + spacing)).toInt())
}
