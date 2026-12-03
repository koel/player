package phanan.koel.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelType

/**
 * A row in a library list, as iOS draws them: 44dp artwork, the title (and maybe a subtitle), a
 * trailing disclosure chevron, and a hairline under the text.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleLines: Int = 1,
    artwork: (@Composable () -> Unit)? = null,
    artworkWidth: Dp = RowLayout.artworkSize,
    trailing: (@Composable () -> Unit)? = null,
    showsChevron: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val textStart = if (artwork != null) RowLayout.horizontalPadding + artworkWidth + RowLayout.artworkTextGap else RowLayout.horizontalPadding
    Row(
        modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .rowDivider(textStart)
            .padding(horizontal = RowLayout.horizontalPadding, vertical = RowLayout.verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(RowLayout.artworkTextGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        artwork?.invoke()
        Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = KoelType.callout.fontSize, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
            subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(it, fontSize = KoelType.footnote.fontSize, color = KoelColors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.invoke()
        if (showsChevron) Chevron()
    }
}

@Composable
fun Chevron() {
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = KoelColors.faintText, modifier = Modifier.size(20.dp))
}
