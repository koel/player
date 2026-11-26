package phanan.koel.shared.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.PlaybackSpeed
import phanan.koel.shared.models.QueueState
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.session.Feature
import phanan.koel.shared.session.Session
import phanan.koel.shared.storage.Preferences
import phanan.koel.shared.stores.PlayableStore
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class SourceLoadException(message: String) : Exception(message)

/** The queue, the radio, and everything that goes on while they play, over a single [AudioEngine]. */
class PlayerController internal constructor(
    api: ApiClient,
    private val playables: PlayableStore,
    private val session: Session,
    private val preferences: Preferences,
    private val scope: CoroutineScope,
    private val engine: AudioEngine,
    private val localFileUrl: (Playable) -> String?,
    onPlayRegistered: (Playable) -> Unit,
    /** How many seconds a song fades into the next when it ends on its own; 0 plays them back to back. */
    private val crossfadeSeconds: () -> Int = { 0 },
    /** How many dB to turn a playable up or down so everything plays at about the same loudness. */
    private val normalizationGain: (Playable) -> Double = { 0.0 },
    private val playbackSpeed: (Playable) -> Double = { PlaybackSpeed.NORMAL },
    episodeProgress: suspend (Episode) -> Double = { 0.0 },
    radioNowPlaying: suspend (RadioStation) -> String? = { null },
    isOffline: () -> Boolean = { false },
    /**
     * How long a source is given to become playable before we give up on it. Without this, a
     * stalled connection leaves the player loading forever: the platform player never times out
     * on its own.
     */
    private val sourceLoadTimeout: Duration = 30.seconds,
    private val random: Random = Random.Default,
) {
    private val stateFlow = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = stateFlow.asStateFlow()

    private val positionFlow = MutableStateFlow(0.0)
    val position: StateFlow<Double> = positionFlow.asStateFlow()

    private val queue = PlayQueue()
    private val radio = RadioTuner(scope, radioNowPlaying, onChange = ::publish)
    private val episodes = EpisodeResume(scope, episodeProgress, isOffline)
    private val sync = ServerSync(api, playables, session, scope, onPlayRegistered)

    private var isPlaying = false
    private var isBuffering = false
    private var hasFailed = false
    private var repeatMode = preferences.repeatMode
    private var volume = preferences.volume

    private var errorCount = 0
    private var loadGeneration = 0
    private var crossfadingFromId: String? = null
    private var pendingCrossfadeGeneration: Int? = null

    /** Set once the engine no longer holds the current item's source (stopped, or replaced by radio). */
    private var detachedAt: Double? = null
    private var hasFinishedQueue = false
    private var playsWhenLoaded = true
    private var engineIsPlaying = false

    private val isRadioMode: Boolean get() = radio.isOn
    private val engineHoldsNoSource: Boolean get() = !isRadioMode && (detachedAt != null || hasFailed)

    init {
        engine.listener = EngineListener()
        engine.setVolume(volume)
        publish()
        scope.launch { playables.vault.entities.collect { publish() } }
    }

    fun replaceQueue(playables: List<Playable>, shuffle: Boolean, autoPlay: Boolean) {
        episodes.cancelLookup()
        ensureInVault(playables)
        val ids = playables.map(Playable::id).distinct()
        queue.replace(if (shuffle) ids.shuffled(random) else ids)
        onQueueChanged()

        if (autoPlay) scope.launch { playAt(0) }
    }

    /**
     * Jumps to [playable] if it's queued, otherwise queues it after the current item first. An episode first looks
     * up where it was left off, possibly on another device, unless offline; picking, skipping, pausing or stopping
     * meanwhile wins.
     */
    fun play(playable: Playable) {
        episodes.whenPositionKnown(playable) { playNow(playable) }
    }

    private fun playNow(playable: Playable) {
        if (!isQueued(playable)) playNext(playable)
        val index = queue.indexOf(playable.id)
        scope.launch { playAt(index) }
    }

    fun playNext(playable: Playable) = playNext(listOf(playable))

    /** The current item stays where it is; the others go right after it, in order. */
    fun playNext(playables: List<Playable>) {
        ensureInVault(playables)
        if (queue.insertAfterCurrent(playables.map(Playable::id))) onQueueChanged()
    }

    fun queueToBottom(playable: Playable) = queueToBottom(listOf(playable))

    /** The current item stays where it is; the others go to the end, in order. */
    fun queueToBottom(playables: List<Playable>) {
        ensureInVault(playables)
        if (queue.moveToBottom(playables.map(Playable::id))) onQueueChanged()
    }

    fun removeFromQueue(playable: Playable) {
        val index = queue.indexOf(playable.id)
        if (index > -1) removeAt(index)
    }

    /** Removing the current item moves playback on to the next one first. */
    fun removeAt(index: Int) {
        if (index == queue.currentIndex) {
            episodes.cancelLookup()
            nextIndex()?.let(queue::idAt)?.let(::playAtLater)
        }

        if (queue.removeAt(index)) onQueueChanged()
    }

    /** [to] is the drop position before the move, as in a reorderable list. */
    fun move(from: Int, to: Int) {
        queue.move(from, to)
        onQueueChanged()
    }

    fun clearQueue() {
        queue.replace(emptyList())
        onQueueChanged()
    }

    fun isQueued(playable: Playable): Boolean = playable.id in queue

    fun play() {
        scope.launch { resume() }
    }

    fun pause() {
        episodes.cancelLookup()
        callOffPendingCrossfade()
        playsWhenLoaded = false
        isPlaying = false
        publish()
        engine.pause()
    }

    fun togglePlayPause() {
        if (isPlaying) pause() else play()
    }

    fun stop() {
        episodes.cancelLookup()
        if (isRadioMode) return stopRadio()

        loadGeneration++
        crossfadingFromId = null
        detachedAt = positionFlow.value
        isPlaying = false
        isBuffering = false
        publish()
        engine.stop()
    }

    fun seek(seconds: Double) {
        callOffPendingCrossfade()
        hasFinishedQueue = false
        positionFlow.value = seconds
        if (engineHoldsNoSource) detachedAt = seconds
        engine.seek(seconds)
    }

    fun skipToNext() {
        if (isRadioMode) return
        episodes.cancelLookup()
        scope.launch { advance() }
    }

    /** Past the first five seconds, "previous" restarts the current item instead. */
    fun skipToPrevious() {
        if (isRadioMode) return
        episodes.cancelLookup()
        if (engine.position > RESTART_THRESHOLD_SECONDS) return seek(0.0)
        val previous = queue.previousIndex(repeatMode) ?: return

        scope.launch { playAt(previous) }
    }

    fun rotateRepeatMode(): RepeatMode {
        repeatMode = repeatMode.next()
        preferences.repeatMode = repeatMode
        publish()
        return repeatMode
    }

    fun setVolume(volume: Double) {
        this.volume = volume
        preferences.volume = volume
        engine.setVolume(volume)
        publish()
    }

    /** Applies a changed loudness setting to what is playing. */
    fun refreshNormalization() {
        if (isRadioMode) return
        val playable = currentPlayable() ?: return
        engine.setNormalizationGain(normalizationGain(playable))
    }

    /** Applies a changed speed setting to what is playing. */
    fun refreshPlaybackSpeed() {
        if (isRadioMode) return
        val playable = currentPlayable() ?: return
        engine.setSpeed(playbackSpeed(playable))
        publish()
    }

    /** Where an episode was left off, in seconds; null if it never played here. */
    fun rememberedPosition(playableId: String): Double? = episodes[playableId]

    /** Seeds where an episode resumes, e.g. from the podcast's saved progress. */
    fun rememberPosition(playableId: String, seconds: Double) {
        episodes.remember(playableId, seconds)
    }

    /** Loads the server-saved queue without starting playback, unless something is already loaded. */
    fun restore(queueState: QueueState) {
        if (!session.supports(Feature.QUEUE_STATE_SYNC) || queueState.playables.isEmpty() || queue.currentId != null || isRadioMode) return

        ensureInVault(queueState.playables)
        queue.replace(queueState.playables.map(Playable::id).distinct())
        hasFinishedQueue = false
        publish()

        scope.launch {
            val current = queueState.currentPlayable?.takeIf(::isQueued)
            if (current != null) {
                val outcome = load(current) ?: return@launch

                val savedPosition = resumablePosition(current, queueState.playbackPosition)
                if (outcome == LoadOutcome.READY) {
                    seekTo(savedPosition)
                } else {
                    detachedAt = savedPosition
                    abandonSource()
                }
            }

            syncQueueState()
        }
    }

    /** Tunes in on the player's own scope, so the caller going away (e.g. leaving the screen) doesn't abort it. */
    @Throws(Exception::class)
    suspend fun playRadio(station: RadioStation): Unit =
        scope.async { runCatching { tuneIn(station) } }.await().getOrThrow()

    private suspend fun tuneIn(station: RadioStation) {
        episodes.cancelLookup()
        if (!isRadioMode && queue.currentId != null) detachedAt = positionFlow.value

        radio.tuneTo(station)
        isPlaying = false
        isBuffering = true
        hasFailed = false
        playsWhenLoaded = true
        publish()

        val generation = ++loadGeneration
        engine.setNormalizationGain(0.0)
        engine.setSpeed(PlaybackSpeed.NORMAL)
        val outcome = loadSource(session.radioStreamUrl(station))
        if (generation != loadGeneration) return

        isBuffering = false

        if (outcome != LoadOutcome.READY) {
            radio.turnOff()
            publish()
            throw SourceLoadException("Could not play ${station.name}.")
        }

        radio.startPolling(station)
        if (!playsWhenLoaded) return publish()

        startEngine()
    }

    fun stopRadio() {
        if (!isRadioMode) return

        loadGeneration++
        engine.stop()
        radio.turnOff()
        isPlaying = false
        isBuffering = false
        hasFailed = false
        publish()
    }

    /** Brings the live radio in line with an edited [station]: a new URL restarts the stream. */
    fun refreshRadioStation(station: RadioStation) {
        val playing = radio.station ?: return
        if (playing.id != station.id) return

        if (playing.url != station.url) {
            scope.launch { runCatching { tuneIn(station) } }
        } else {
            radio.update(station)
            publish()
        }
    }

    fun cleanUpUponLogout() {
        stopRadio()
        loadGeneration++
        engine.stop()
        queue.clear()
        isPlaying = false
        isBuffering = false
        hasFailed = false
        errorCount = 0
        detachedAt = null
        hasFinishedQueue = false
        crossfadingFromId = null
        pendingCrossfadeGeneration = null
        playsWhenLoaded = true
        engineIsPlaying = false
        episodes.clear()
        sync.reset()
        positionFlow.value = 0.0
        publish()
    }

    private suspend fun resume() {
        playsWhenLoaded = true
        val station = radio.station
        if (station != null) {
            if (hasFailed) {
                runCatching { tuneIn(station) }
                return
            }

            return startEngine()
        }

        if (episodes.isLookingUp) return
        val current = currentPlayable() ?: return

        // The engine holds no usable source after a failure, so play has to reload the current item rather than
        // resume it.
        if (hasFailed) return startPlaying(current, startAt = detachedAt)

        if (hasFinishedQueue) return startPlaying(current, startAt = 0.0)

        val resumeAt = detachedAt
        if (resumeAt != null) return startPlaying(current, startAt = resumeAt)

        startEngine()
    }

    private fun startEngine() {
        isPlaying = true
        publish()
        engine.play()
    }

    private suspend fun advance(autoPlay: Boolean = true) {
        playAt(nextIndex() ?: return, autoPlay = autoPlay)
    }

    private fun nextIndex(): Int? = queue.nextIndex(repeatMode)

    private fun playAtLater(playableId: String) {
        scope.launch { playAt(queue.indexOf(playableId)) }
    }

    /** A [startAt] picks the current item back up where it left off; without one, it's a fresh play. */
    private suspend fun playAt(index: Int, startAt: Double? = null, autoPlay: Boolean = true) {
        startPlaying(queue.idAt(index)?.let(playables::byId) ?: return, startAt, autoPlay)
    }

    /** Also plays an item no longer queued, as the current one can be after the queue changed under it. */
    private suspend fun startPlaying(playable: Playable, startAt: Double?, autoPlay: Boolean = true) {
        val startPosition = resumablePosition(playable, startAt ?: episodes[playable.id] ?: 0.0)
        if (startAt == null) sync.forgetPlay(playable.id)
        hasFinishedQueue = false
        playsWhenLoaded = autoPlay

        radio.turnOff()

        val outcome = load(playable) ?: return

        if (outcome == LoadOutcome.READY) {
            errorCount = 0
            seekTo(startPosition)
            if (!playsWhenLoaded) return publish()

            startEngine()
            sync.reportPosition(playable.id, engine.position.toInt())
            return
        }

        errorCount++
        abandonSource()
        if (shouldSkipPast(outcome)) advance(autoPlay = playsWhenLoaded)
    }

    /**
     * A stalled load means the connection is at fault, not the item, and the next one would stall
     * just the same. Every other failure belongs to this item alone, so move past it — but a run
     * of them is something systematic that churning through the queue would only hide.
     */
    private fun shouldSkipPast(outcome: LoadOutcome) =
        outcome == LoadOutcome.FAILED && errorCount < MAX_ERROR_COUNT

    /** A position saved as the item ended would only end it again; such an item starts over. */
    private fun resumablePosition(playable: Playable, seconds: Double): Double =
        if (playable.length > 0 && seconds >= playable.length - FINISHED_MARGIN) 0.0 else seconds

    /** Null when something else started loading meanwhile. */
    private suspend fun load(playable: Playable): LoadOutcome? {
        val generation = beginLoad(playable)
        engine.setNormalizationGain(normalizationGain(playable))
        engine.setSpeed(playbackSpeed(playable))
        val outcome = loadSource(sourceUrlOf(playable))
        return outcome.takeIf { generation == loadGeneration }
    }

    private fun beginLoad(playable: Playable): Int {
        queue.currentId = playable.id
        hasFailed = false
        isBuffering = true
        detachedAt = null
        sync.forgetReportedPosition()
        positionFlow.value = 0.0
        publish()
        return ++loadGeneration
    }

    private suspend fun loadSource(url: String): LoadOutcome = awaitLoad(sourceLoadTimeout) { onReady, onFailure ->
        engine.load(url, onReady, onFailure)
    }

    /**
     * Starts the next item [crossfadeSeconds] of real time before the current one ends, when both support it. After a
     * seek into that window, the fade takes what's left of the current item.
     */
    private fun crossfadeIfDue(playable: Playable, seconds: Double) {
        val duration = crossfadeSeconds()
        if (duration <= 0 || !engine.canCrossfade || !playable.supportsCrossfade || repeatMode == RepeatMode.ONE || !isPlaying) return

        val remaining = (playable.length - seconds) / playbackSpeed(playable)
        if (remaining > duration) {
            if (crossfadingFromId == playable.id) crossfadingFromId = null
            return
        }
        if (crossfadingFromId == playable.id || remaining < MIN_CROSSFADE_SECONDS) return

        val next = nextIndex()?.let(queue::idAt)?.let(playables::byId)?.takeIf { it.supportsCrossfade } ?: return
        if (next.id == playable.id) return

        crossfadingFromId = playable.id
        scope.launch { crossfadeTo(next, remaining) }
    }

    /** If the next item can't load in time, the current one plays out and the queue moves on as usual. */
    private suspend fun crossfadeTo(next: Playable, seconds: Double) {
        val generation = ++loadGeneration
        pendingCrossfadeGeneration = generation
        val outcome = awaitLoad(sourceLoadTimeout) { onReady, onFailure ->
            engine.crossfade(sourceUrlOf(next), seconds, normalizationGain(next), playbackSpeed(next), onReady, onFailure)
        }
        if (generation != loadGeneration) return

        pendingCrossfadeGeneration = null
        if (outcome != LoadOutcome.READY) return

        queue.currentId?.let(sync::forgetPlay)
        sync.forgetPlay(next.id)
        queue.currentId = next.id
        errorCount = 0
        detachedAt = null
        positionFlow.value = 0.0
        publish()
        sync.reportPosition(next.id, 0)
    }

    /** A seek, pause or skip means the user is no longer heading into the next item. */
    private fun callOffPendingCrossfade() {
        if (pendingCrossfadeGeneration != loadGeneration) return

        pendingCrossfadeGeneration = null
        crossfadingFromId = null
        loadGeneration++
        engine.cancelCrossfade()
    }

    /** Tears down a source that stalled or errored, leaving a state the user can retry or skip out of. */
    private fun abandonSource() {
        hasFailed = true
        isPlaying = false
        engineIsPlaying = false
        isBuffering = false
        publish()
        engine.stop()
    }

    private fun seekTo(seconds: Double) {
        engine.seek(seconds)
        positionFlow.value = seconds
    }

    private fun sourceUrlOf(playable: Playable): String = localFileUrl(playable) ?: session.sourceUrl(playable)

    private fun ensureInVault(candidates: List<Playable>) {
        val missing = candidates.filter { playables.byId(it.id) == null }
        if (missing.isNotEmpty()) playables.sync(missing)
    }

    private fun onQueueChanged() {
        publish()
        syncQueueState()
    }

    private fun currentPlayable(): Playable? = queue.currentId?.let(playables::byId)

    private fun onPositionChanged(seconds: Double) {
        if (isRadioMode) return

        positionFlow.value = seconds
        val playable = currentPlayable() ?: return
        sync.registerPlayIfDue(playable, seconds)
        reportProgressIfDue(playable, seconds)
        crossfadeIfDue(playable, seconds)
    }

    private fun reportProgressIfDue(playable: Playable, seconds: Double) {
        val second = sync.reportProgressIfDue(playable.id, seconds) ?: return
        episodes.rememberProgress(playable, second)
    }

    private fun onFinished() {
        if (isRadioMode) return

        queue.currentId?.let(sync::forgetPlay)
        queue.currentId?.let(episodes::rememberPlayedThrough)
        engineIsPlaying = false

        if (repeatMode == RepeatMode.ONE) {
            seekTo(0.0)
            engine.play()
            return
        }

        if (nextIndex() == null) {
            hasFinishedQueue = true
            isPlaying = false
            publish()
            return
        }

        scope.launch { advance() }
    }

    private fun onFailed() {
        if (!isRadioMode) {
            detachedAt = positionFlow.value
            return abandonSource()
        }

        hasFailed = true
        isPlaying = false
        isBuffering = false
        publish()
    }

    private fun syncQueueState() = sync.syncQueue(queue.ids, queue.currentId)

    private fun publish() {
        stateFlow.value = PlaybackState(
            queue = queue.ids.mapNotNull(playables::byId),
            currentIndex = queue.currentIndex,
            current = currentPlayable(),
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            hasFailed = hasFailed,
            repeatMode = repeatMode,
            volume = volume,
            radioStation = radio.station,
            radioStreamTitle = radio.streamTitle,
            speed = currentPlayable()?.takeUnless { isRadioMode }?.let(playbackSpeed) ?: PlaybackSpeed.NORMAL,
        )
    }

    private inner class EngineListener : AudioEngineListener {
        override fun onPositionChanged(seconds: Double) = this@PlayerController.onPositionChanged(seconds)

        /** The engine stopping on its own, e.g. headphones unplugged, also calls off what is still loading. */
        override fun onPlayingChanged(playing: Boolean) {
            if (engineIsPlaying && !playing) {
                playsWhenLoaded = false
                callOffPendingCrossfade()
            }
            engineIsPlaying = playing
            isPlaying = playing
            publish()
        }

        override fun onBufferingChanged(buffering: Boolean) {
            isBuffering = buffering
            publish()
        }

        override fun onFinished() = this@PlayerController.onFinished()

        override fun onFailed(message: String) = this@PlayerController.onFailed()
    }

    companion object {
        /**
         * How many items in a row may fail before playback gives up rather than keep skipping. Low,
         * because the common cause of a run of failures is a dead connection, and each skip costs
         * the user their place in the queue.
         */
        const val MAX_ERROR_COUNT = 3

        /** Seconds from the end within which an item counts as played through; the last progress report can be a full interval early. */
        private const val FINISHED_MARGIN = ServerSync.PROGRESS_REPORT_INTERVAL_SECONDS + 1.0

        private const val RESTART_THRESHOLD_SECONDS = 5.0

        /** Position updates come every half second; a bigger jump is a seek. */
        private const val MIN_CROSSFADE_SECONDS = 1.0
    }
}
