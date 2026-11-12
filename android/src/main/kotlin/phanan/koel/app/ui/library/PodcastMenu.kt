package phanan.koel.app.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ActionsSheet
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.shared.models.Podcast
import phanan.koel.shared.ui.PodcastAddFailure
import phanan.koel.shared.util.isWebUrl

/** A podcast's long-press menu, with its Unsubscribe confirmation. */
@Composable
fun PodcastMenuSheet(podcast: Podcast, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var isConfirming by remember { mutableStateOf(false) }
    if (isConfirming) {
        PodcastUnsubscribe(podcast, onDismiss) { actions.unsubscribe(podcast) }
        return
    }
    ActionsSheet(onDismiss, actions.podcastMenu(podcast, onUnsubscribe = { isConfirming = true })) {
        PreviewCard(podcast.imageUrl, podcast.title, podcast.author)
    }
}

@Composable
fun PodcastUnsubscribe(podcast: Podcast, onDismiss: () -> Unit, onUnsubscribe: () -> Unit) {
    ConfirmDialog(
        title = "Unsubscribe?",
        message = "Unsubscribe from “${podcast.title}”?",
        confirmLabel = "Unsubscribe",
        onDismiss = onDismiss,
        onConfirm = onUnsubscribe,
    )
}

@Composable
fun AddPodcastSheet(onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(
        title = "Add Podcast",
        fields = listOf(FormField("Podcast RSS URL", isRequired = true, keyboardType = KeyboardType.Uri)),
        submitLabel = "Add",
        onDismiss = onDismiss,
    ) { (url) ->
        if (!url.isWebUrl) throw Exception("Enter a valid http or https address.")
        runCatching { app.core.podcasts.add(url) }.getOrElse { throw Exception(PodcastAddFailure.message(it)) }
        app.messages.show("Podcast added")
    }
}
