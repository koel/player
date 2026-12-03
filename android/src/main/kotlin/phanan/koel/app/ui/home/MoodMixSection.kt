package phanan.koel.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.SectionContentGap
import phanan.koel.app.ui.components.SectionTitle
import phanan.koel.app.ui.theme.LocalBrandColor
import phanan.koel.shared.models.MoodMix

object MoodMixes {
    const val TITLE = "Mood Mixes"
    const val NOT_ENOUGH_SONGS = "Not enough analyzed songs for this mood yet."
}

private val TileSpacing = 12.dp

/** The SaaS mixes picked from analyzed songs; a tile replaces the queue with a fresh pick. */
@Composable
fun MoodMixSection() {
    Column(verticalArrangement = Arrangement.spacedBy(SectionContentGap)) {
        SectionTitle(MoodMixes.TITLE)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(TileSpacing)) {
            MoodMix.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(TileSpacing)) {
                    pair.forEach { mix -> MoodMixTile(mix, Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MoodMixTile(mix: MoodMix, modifier: Modifier) {
    val app = LocalAppModel.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    Surface(
        onClick = {
            isLoading = true
            scope.launch {
                runCatching { app.core.moodMixes.fetchSongs(mix) }
                    .onSuccess { songs ->
                        if (songs.isEmpty()) app.messages.show(MoodMixes.NOT_ENOUGH_SONGS, icon = Icons.Outlined.Info)
                        else app.actions.play(songs)
                    }
                    .onFailure { app.messages.showError() }
                isLoading = false
            }
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF000000 or mix.rgb.toLong()),
        contentColor = Color.White,
        modifier = modifier.height(112.dp).alpha(if (isLoading) 0.6f else 1f).semantics { contentDescription = "Play the ${mix.title} mix" },
    ) {
        Box(Modifier.padding(16.dp)) {
            Column {
                Icon(mix.icon, contentDescription = null, modifier = Modifier.size(28.dp).alpha(0.85f))
                Spacer(Modifier.weight(1f))
                Text(mix.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            Box(
                Modifier.align(Alignment.BottomEnd).size(36.dp).background(LocalBrandColor.current, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private val MoodMix.icon: ImageVector
    get() = when (this) {
        MoodMix.CHILL -> Icons.Filled.Waves
        MoodMix.FEEL_GOOD -> Icons.Filled.WbSunny
        MoodMix.ENERGY -> Icons.Filled.Bolt
        MoodMix.ROMANCE -> Icons.Filled.Favorite
        MoodMix.SAD -> Icons.Filled.Thunderstorm
        MoodMix.INTENSE -> Icons.Filled.LocalFireDepartment
    }
