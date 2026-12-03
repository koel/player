package phanan.koel.app.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.collections.ArtistInfoSheet
import phanan.koel.app.ui.components.ActionsSheet
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.shared.models.Artist

/** An artist's long-press menu, with its Info and Edit sheets. */
@Composable
fun ArtistMenuSheet(artist: Artist, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    var shown by remember { mutableStateOf<String?>(null) }
    when (shown) {
        "info" -> ArtistInfoSheet(artist, onDismiss)
        "edit" -> ArtistEditSheet(artist, onDismiss)
        else -> ActionsSheet(onDismiss, app.entityActions.artistMenu(artist, onInfo = { shown = "info" }, onEdit = { shown = "edit" })) {
            PreviewCard(artist.imageUrl, artist.name, null, isCircular = true)
        }
    }
}

@Composable
fun ArtistEditSheet(artist: Artist, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(title = "Edit Artist", fields = listOf(FormField("Artist Name", artist.name, isRequired = true)), onDismiss = onDismiss) { (name) ->
        runCatching { app.core.artists.update(artist, name) }.getOrElse { throw Exception("Could not update artist.") }
        app.messages.show("Artist updated")
    }
}
