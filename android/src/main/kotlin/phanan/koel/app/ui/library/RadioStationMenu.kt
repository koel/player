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
import phanan.koel.app.ui.components.FormFieldKind
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.util.isWebUrl

/** New Station when [station] is null, otherwise Edit Station. */
@Composable
fun RadioStationFormSheet(station: RadioStation?, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(
        title = if (station == null) "New Station" else "Edit Station",
        fields = listOf(
            FormField("Station Name", station?.name.orEmpty(), isRequired = true),
            FormField("Stream URL", station?.url.orEmpty(), isRequired = true, keyboardType = KeyboardType.Uri),
            FormField("Description (optional)", station?.description.orEmpty(), isSingleLine = false),
            FormField("Accessible to all users", (station?.isPublic ?: false).toString(), kind = FormFieldKind.Toggle),
        ),
        submitLabel = if (station == null) "Add" else "Save",
        onDismiss = onDismiss,
    ) { (name, url, description, isPublic) ->
        if (!url.isWebUrl) throw Exception("Enter a valid http or https stream address.")
        val stations = app.core.radioStations
        if (station == null) {
            runCatching { stations.create(name, url, description.ifBlank { null }, isPublic.toBoolean()) }.getOrElse { throw Exception("Could not add station.") }
            app.messages.show("Station added")
        } else {
            runCatching { stations.update(station, name, url, description.ifBlank { null }, isPublic.toBoolean()) }.getOrElse { throw Exception("Could not update station.") }
            if (app.core.player.state.value.radioStation?.id == station.id) {
                stations.byId(station.id)?.let(app.core.player::refreshRadioStation)
            }
            app.messages.show("Station updated")
        }
    }
}

/** A station's long-press menu, with its Edit sheet and Delete confirmation. */
@Composable
fun RadioStationMenuSheet(station: RadioStation, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var shown by remember { mutableStateOf<String?>(null) }
    when (shown) {
        "edit" -> RadioStationFormSheet(station, onDismiss)
        "delete" -> RadioStationDeletion(station, onDismiss) { actions.delete(station) }
        else -> ActionsSheet(onDismiss, actions.stationMenu(station, onEdit = { shown = "edit" }, onDelete = { shown = "delete" })) {
            PreviewCard(station.logo, station.name, station.description)
        }
    }
}

@Composable
fun RadioStationDeletion(station: RadioStation, onDismiss: () -> Unit, onDelete: () -> Unit) {
    ConfirmDialog(
        title = "Delete station?",
        message = "Delete “${station.name}”? This cannot be undone.",
        confirmLabel = "Delete",
        onDismiss = onDismiss,
        onConfirm = onDelete,
    )
}
