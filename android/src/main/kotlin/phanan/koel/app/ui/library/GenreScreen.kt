package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.collections.CollectionHeader
import phanan.koel.app.ui.collections.CollectionScreen
import phanan.koel.app.ui.collections.SongIndex
import phanan.koel.app.ui.components.FilterField
import phanan.koel.app.ui.components.LoadMore
import phanan.koel.app.ui.components.PlayableRow
import phanan.koel.app.ui.components.SortMenu
import phanan.koel.app.ui.components.SortSetting
import phanan.koel.app.ui.components.playableListStates
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.components.rememberSortSetting
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.PlayableSortField
import phanan.koel.shared.models.SortOptions
import phanan.koel.shared.models.SortOrder
import phanan.koel.shared.models.filtered
import phanan.koel.shared.util.pluralized
import phanan.koel.app.ui.components.AlphabetIndexBarWidth

/** A genre's songs under a collection header, a page at a time, sorted by the server and filtered here. */
@Composable
fun GenreScreen(genreId: String, name: String) {
    val app = LocalAppModel.current
    val songs = retain(genreId) { mutableStateListOf<Playable>() }
    var nextPage by retain(genreId) { mutableStateOf<Int?>(1) }
    var sortChanges by retain(genreId) { mutableIntStateOf(0) }
    var sort by rememberSortSetting("genre.sort", SortSetting(PlayableSortField.TITLE, SortOrder.ASC))
    var filter by rememberSaveable { mutableStateOf("") }
    val shown = songs.toList().filtered(filter)
    val songIndex = SongIndex.ifSortedByTitle(shown, sort)
    val songCount = app.core.genres.byId(genreId)?.songCount

    suspend fun loadNextPage() {
        val page = nextPage ?: return
        val sortChangesAtRequest = sortChanges
        val result = app.core.playables.fetchPageForGenre(genreId, page, sort.field, sort.order)
        if (sortChanges != sortChangesAtRequest) return
        songs.addAll(result.items.filter { new -> songs.none { it.id == new.id } })
        nextPage = result.nextPage
    }

    val loading = rememberLoading(genreId to sortChanges) { loadNextPage() }

    CollectionScreen(
        title = name,
        isLoading = false,
        coverUrl = songs.firstOrNull()?.artworkUrl,
        songIndex = songIndex,
        actions = {
            SortMenu(SortOptions.genreSongs, sort) { new ->
                sort = new
                songs.clear()
                nextPage = 1
                sortChanges++
            }
        },
    ) {
        if (songs.isNotEmpty()) {
            item(key = "header") {
                CollectionHeader(
                    artworkUrl = songs.firstOrNull()?.artworkUrl,
                    title = name,
                    detail = songCount?.let { pluralized(it, "song") },
                    canPlay = shown.isNotEmpty(),
                    onPlay = { app.actions.play(shown) },
                    onShuffle = { app.actions.play(shown, shuffled = true) },
                )
            }
            item(key = "filter") { FilterField(filter, { filter = it }) }
        }
        playableListStates(songs.isEmpty(), loading, emptyTitle = EmptyState.NoSongs.title, filter = filter, hasNoResults = shown.isEmpty())
        items(shown, key = { it.id }) { song ->
            PlayableRow(song, modifier = Modifier.padding(end = if (songIndex != null) AlphabetIndexBarWidth else 0.dp))
        }
        if (songs.isNotEmpty() && nextPage != null) {
            item(key = "load-more") { LoadMore(songs.size) { loadNextPage() } }
        }
    }
}
