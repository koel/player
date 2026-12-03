package phanan.koel.shared.player

import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.PlaybackSpeed
import phanan.koel.shared.models.RadioStation

data class PlaybackState(
    val queue: List<Playable> = emptyList(),
    /** -1 when the current playable is not (or no longer) in the queue. */
    val currentIndex: Int = -1,
    val current: Playable? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasFailed: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.NONE,
    val volume: Double = 0.7,
    val radioStation: RadioStation? = null,
    val radioStreamTitle: String? = null,
    val speed: Double = PlaybackSpeed.NORMAL,
) {
    val isRadioMode: Boolean get() = radioStation != null

    /** Whether the position is moving: not while paused, nor while waiting on a slow or lost connection. */
    val isAdvancing: Boolean get() = isPlaying && !isBuffering

    /** What to tell the listener when the current song, episode or station won't play. */
    val failureMessage: String
        get() {
            val noun = if (isRadioMode) "station" else current?.noun ?: "song"
            return "Couldn't play this $noun"
        }
}
