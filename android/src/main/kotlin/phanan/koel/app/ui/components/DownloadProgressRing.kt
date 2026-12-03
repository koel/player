package phanan.koel.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.LocalBrandColor

/** The Download and Downloaded icons' size, which the ring matches so the row doesn't jump. */
val DownloadIconSize = 22.dp

/** The box every state of the download button sits in, so the row doesn't shift as a download goes on. */
val DownloadSlotWidth = 28.dp
val DownloadSlotHeight = 32.dp

/** Material's circle icons leave this much space around the circle. */
private val IconCircleInset = DownloadIconSize * 2 / 24
private val RingWidth = 1.5.dp
private val StopSquareSize = (DownloadIconSize - IconCircleInset * 2) / 3

/** A running download: the ring fills as it arrives (or spins while the size is unknown), and tapping the stop square cancels it. */
@Composable
fun DownloadProgressRing(progress: Double?, cancel: () -> Unit) {
    val brandColor = LocalBrandColor.current
    val trackColor = KoelColors.secondaryText.copy(alpha = 0.4f)
    Box(
        Modifier
            .size(width = DownloadSlotWidth, height = DownloadSlotHeight)
            .clickable(onClick = cancel)
            .clearAndSetSemantics {
                contentDescription = "Cancel Download"
                role = Role.Button
                progressBarRangeInfo = progress?.let { ProgressBarRangeInfo(it.toFloat(), 0f..1f) } ?: ProgressBarRangeInfo.Indeterminate
                onClick { cancel(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (progress == null) {
            CircularProgressIndicator(Modifier.size(DownloadIconSize).padding(IconCircleInset), color = brandColor, strokeWidth = RingWidth, trackColor = trackColor, gapSize = 0.dp)
        } else {
            val shownProgress by animateFloatAsState(progress.toFloat(), label = "downloadProgress")
            CircularProgressIndicator(
                progress = { shownProgress },
                modifier = Modifier.size(DownloadIconSize).padding(IconCircleInset),
                color = brandColor,
                strokeWidth = RingWidth,
                trackColor = trackColor,
                gapSize = 0.dp,
            )
        }
        Box(Modifier.size(StopSquareSize).background(brandColor, RoundedCornerShape(StopSquareSize / 4)))
    }
}
