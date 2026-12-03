package phanan.koel.app.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.SortSetting
import phanan.koel.shared.models.PlayableSortField
import phanan.koel.shared.models.SortOptions
import phanan.koel.shared.models.SortOrder

@Composable
fun ArtistSongsScreen(artistId: String) {
    val app = LocalAppModel.current
    val artist by remember(artistId) { app.core.artists.observe(artistId) }.collectAsState(app.core.artists.byId(artistId))
    val songs by remember(artistId) { app.core.playables.artistSongs(artistId) }.collectAsState(emptyList())

    PlayableListScreen(
        title = artist?.name ?: "Songs",
        playables = songs,
        empty = EmptyState.NoSongs,
        load = { app.core.playables.fetchForArtist(artistId, forceRefresh = true) },
        sort = ListSort(SortOptions.artistSongs, "artist.sort", SortSetting(PlayableSortField.TITLE, SortOrder.ASC)),
        isLargeTitle = false,
    )
}
