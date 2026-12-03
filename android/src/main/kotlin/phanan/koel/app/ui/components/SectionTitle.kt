package phanan.koel.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelType

/** From a section heading to the top of the content below it, whether cards, rows or text. */
val SectionContentGap = 16.dp

/** Between one section of a screen and the next. */
val SectionSpacing = 32.dp

/** Space to leave under a heading when rows follow, since rows already pad their own top. */
val SectionGapAboveRows = SectionContentGap - RowLayout.verticalPadding

/**
 * The one section heading used across the app. The screen decides the gaps around it.
 * With [onShowAll], a small chevron follows it and the two open the full list. [trailing] sits at
 * the far end, like the queue's Clear button.
 */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    onShowAll: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = if (onShowAll != null) Modifier.clickable(role = Role.Button, onClickLabel = "Show All", onClick = onShowAll) else Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge.merge(KoelType.title3Bold))
            if (onShowAll != null) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = KoelColors.secondaryText,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

/** Empties the list under a section title, like the queue. */
@Composable
fun SectionClearButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text("Clear", color = KoelColors.destructiveSwipe, fontSize = KoelType.body.fontSize)
    }
}
