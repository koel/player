package phanan.koel.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import phanan.koel.shared.models.RadioStation

/** The station's logo, or an antenna when it has none. */
@Composable
fun RadioStationLogo(station: RadioStation, size: Dp) {
    Artwork(station.logo, size = size, cornerRadius = RowLayout.artworkCornerRadius, fallbackIcon = Icons.Outlined.CellTower)
}
