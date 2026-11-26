package phanan.koel.shared.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.storage.Preferences

/** Server facts learned from `GET /data`; null until the app has loaded them. */
class Session(
    private val preferences: Preferences,
    private val losslessFormats: List<LosslessFormat> = emptyList(),
) {
    private val serverInfoState = MutableStateFlow<ServerInfo?>(null)
    val serverInfo: StateFlow<ServerInfo?> = serverInfoState.asStateFlow()

    fun supports(feature: Feature): Boolean = serverInfo.value?.supports(feature) ?: false

    val isKoelPlus: Boolean get() = serverInfo.value?.koelPlus == true

    val usesMediaBrowser: Boolean get() = serverInfo.value?.usesMediaBrowser == true

    val usesMoodMixes: Boolean get() = serverInfo.value?.usesMoodMixes == true

    internal fun update(info: ServerInfo?) {
        serverInfoState.value = info
    }

    private val mediaHost: String
        get() = (serverInfo.value?.cdnUrl?.takeIf { it.isNotBlank() } ?: preferences.host.orEmpty()).trimEnd('/')

    /** Lossless files the device plays itself stream as they are; the server converts only what it can't play. */
    fun sourceUrl(playable: Playable): String =
        "$mediaHost/play/${playable.id}?t=${preferences.audioToken.orEmpty()}" +
            losslessFormats.joinToString("") { "&lossless[]=${it.queryValue}" }

    fun radioStreamUrl(station: RadioStation): String =
        "${preferences.host.orEmpty()}/radio/stream/${station.id}?t=${preferences.audioToken.orEmpty()}"
}
