package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.LibraryRow
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.util.pluralized

@Composable
fun GenresScreen() {
    val app = LocalAppModel.current
    val genres by app.core.genres.items.collectAsStateWithLifecycle()
    val loading = rememberLoading { app.core.genres.fetch() }

    RefreshableListScaffold(
        title = "Genres",
        loading = loading,
        isEmpty = genres.isEmpty(),
        placeholder = { ListPlaceholder(loading, "No genres", emptyIcon = Icons.Outlined.Piano) },
    ) { topPadding ->
        LazyColumn(contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
            items(genres, key = { it.id }) { genre ->
                val name = genre.displayName
                LibraryRow(title = name, subtitle = pluralized(genre.songCount, "song")) {
                    app.navigator.push(Route.Genre(genre.id, name))
                }
            }
        }
    }
}
