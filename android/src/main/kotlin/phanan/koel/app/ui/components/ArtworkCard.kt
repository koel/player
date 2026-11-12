package phanan.koel.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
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
 * Square artwork with two lines below, for album, artist and podcast grids and carousels.
 * With a null [size] the card fills the width it's given, as grid cells do.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArtworkCard(
    artworkUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    size: Dp? = 144.dp,
    isCircular: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .then(if (size != null) Modifier.width(size) else Modifier.fillMaxWidth())
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = if (isCircular) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Artwork(
            artworkUrl,
            size = size,
            cornerRadius = 10.dp,
            isCircle = isCircular,
            modifier = if (size == null) Modifier.fillMaxWidth().aspectRatio(1f) else Modifier,
        )
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium.merge(KoelType.subheadline), maxLines = 1, overflow = TextOverflow.Ellipsis)
        subtitle?.let {
            Spacer(Modifier.height(1.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodySmall.merge(KoelType.footnote),
                color = KoelColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
