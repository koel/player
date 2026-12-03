package phanan.koel.shared.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.Playable

/** Where each episode was left off, here or, looked up before its first play, on another device. */
internal class EpisodeResume(
    private val scope: CoroutineScope,
    private val episodeProgress: suspend (Episode) -> Double,
    private val isOffline: () -> Boolean,
) {
    private val positions = mutableMapOf<String, Double>()
    private var lookup: Job? = null

    val isLookingUp: Boolean get() = lookup?.isActive == true

    /** Runs [play] right away, or once the server says where [playable] was left off. */
    fun whenPositionKnown(playable: Playable, play: () -> Unit) {
        cancelLookup()
        if (playable !is Episode || playable.id in positions || isOffline()) return play()

        lookup = scope.launch {
            positions[playable.id] = episodeProgress(playable)
            play()
        }
    }

    fun cancelLookup() {
        lookup?.cancel()
    }

    operator fun get(playableId: String): Double? = positions[playableId]

    fun remember(playableId: String, seconds: Double) {
        positions[playableId] = seconds
    }

    fun rememberProgress(playable: Playable, second: Int) {
        if (playable.resumesWhereLeftOff) positions[playable.id] = second.toDouble()
    }

    /** Replaying an episode played to its end starts it over, not at the last position reported before the end. */
    fun rememberPlayedThrough(playableId: String) {
        if (playableId in positions) positions[playableId] = 0.0
    }

    fun clear() {
        cancelLookup()
        positions.clear()
    }
}
