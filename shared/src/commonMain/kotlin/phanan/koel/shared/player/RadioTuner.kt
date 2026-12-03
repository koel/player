package phanan.koel.shared.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import phanan.koel.shared.models.RadioStation
import kotlin.time.Duration.Companion.seconds

/** The station tuned in to, if any, and the stream title polled from it while it plays. */
internal class RadioTuner(
    private val scope: CoroutineScope,
    private val nowPlaying: suspend (RadioStation) -> String?,
    private val onChange: () -> Unit,
) {
    var station: RadioStation? = null
        private set

    var streamTitle: String? = null
        private set

    private var pollingJob: Job? = null

    val isOn: Boolean get() = station != null

    fun tuneTo(station: RadioStation) {
        stopPolling()
        this.station = station
        streamTitle = null
    }

    /** Takes an edit of the tuned station that doesn't touch its stream. */
    fun update(station: RadioStation) {
        this.station = station
    }

    fun startPolling(station: RadioStation) {
        pollingJob = scope.launch {
            delay(FIRST_POLL_DELAY)
            while (true) {
                fetchNowPlaying(station)
                delay(POLL_INTERVAL)
            }
        }
    }

    fun turnOff() {
        stopPolling()
        station = null
        streamTitle = null
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private suspend fun fetchNowPlaying(station: RadioStation) {
        val title = runCatching { nowPlaying(station) }.getOrElse { return }

        if (this.station?.id != station.id || title == streamTitle) return
        streamTitle = title
        onChange()
    }

    private companion object {
        val FIRST_POLL_DELAY = 2.seconds
        val POLL_INTERVAL = 15.seconds
    }
}
