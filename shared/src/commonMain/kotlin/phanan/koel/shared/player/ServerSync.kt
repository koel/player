package phanan.koel.shared.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.models.Playable
import phanan.koel.shared.session.Feature
import phanan.koel.shared.session.Session
import phanan.koel.shared.stores.PlayableStore

/** Tells the server what is queued, where playback is, and what got played; never blocks or fails playback. */
internal class ServerSync(
    private val api: ApiClient,
    private val playables: PlayableStore,
    private val session: Session,
    private val scope: CoroutineScope,
    private val onPlayRegistered: (Playable) -> Unit,
) {
    private val queueStateUpdates = Channel<JsonObject>(Channel.CONFLATED)
    private var lastReportedSecond = -1
    private val registeredPlays = mutableSetOf<String>()

    private val syncsQueueState: Boolean get() = session.supports(Feature.QUEUE_STATE_SYNC)

    init {
        scope.launch {
            for (body in queueStateUpdates) runCatching { api.put("queue/state", body) }
        }
    }

    fun syncQueue(ids: List<String>, currentId: String?) {
        if (!syncsQueueState) return

        val body = buildJsonObject {
            putJsonArray("songs") { ids.forEach { add(JsonPrimitive(it)) } }
            put("song", if (ids.isEmpty()) "" else currentId.orEmpty())
        }
        queueStateUpdates.trySend(body)
    }

    fun reportPosition(playableId: String, second: Int) {
        lastReportedSecond = second
        if (!syncsQueueState) return

        val body = buildJsonObject {
            put("song", playableId)
            put("position", second)
        }
        scope.launch { runCatching { api.put("queue/playback-status", body) } }
    }

    /** The whole second reported, or null when it isn't time to report yet. */
    fun reportProgressIfDue(playableId: String, seconds: Double): Int? {
        val second = seconds.toInt()
        if (second % PROGRESS_REPORT_INTERVAL_SECONDS != 0 || second == lastReportedSecond) return null

        reportPosition(playableId, second)
        return second
    }

    fun forgetReportedPosition() {
        lastReportedSecond = -1
    }

    /** Counts a play once a quarter of [playable] has played, once per play-through. */
    fun registerPlayIfDue(playable: Playable, seconds: Double) {
        if (playable.length <= 0 || seconds / playable.length <= PLAY_COUNT_THRESHOLD) return
        if (!registeredPlays.add(playable.id)) return

        onPlayRegistered(playable)
        scope.launch {
            runCatching {
                val response = api.post("interaction/play", buildJsonObject { put("song", playable.id) })
                val playCount = response.jsonObject["play_count"]?.jsonPrimitive?.intOrNull ?: return@runCatching
                playables.update(playable.id) { it.withPlayCount(playCount) }
            }
        }
    }

    /** The next play-through of [playableId] counts again. */
    fun forgetPlay(playableId: String) {
        registeredPlays.remove(playableId)
    }

    fun reset() {
        lastReportedSecond = -1
        registeredPlays.clear()
        queueStateUpdates.tryReceive()
    }

    companion object {
        const val PROGRESS_REPORT_INTERVAL_SECONDS = 5
        private const val PLAY_COUNT_THRESHOLD = 0.25
    }
}
