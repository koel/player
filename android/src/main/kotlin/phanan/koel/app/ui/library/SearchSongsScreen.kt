package phanan.koel.app.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.shared.models.Playable

@Composable
fun SearchSongsScreen(keywords: String) {
    val app = LocalAppModel.current
    var songs by retain(keywords) { mutableStateOf(emptyList<Playable>()) }

    PlayableListScreen(
        title = keywords,
        playables = songs,
        empty = EmptyState.NoSongs,
        load = { songs = app.core.search.searchPlayables(keywords) },
        filterPrompt = null,
        isLargeTitle = false,
        canRefresh = false,
    )
}
