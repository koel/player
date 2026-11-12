package phanan.koel.shared.player

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration

internal enum class LoadOutcome { READY, FAILED, TIMED_OUT }

/** Waits for whichever of [start]'s callbacks comes first; only the first one counts. */
internal suspend fun awaitLoad(
    timeout: Duration,
    start: (onReady: () -> Unit, onFailure: (String) -> Unit) -> Unit,
): LoadOutcome =
    withTimeoutOrNull(timeout) {
        suspendCancellableCoroutine { continuation ->
            fun settle(outcome: LoadOutcome) {
                if (continuation.isActive) continuation.resume(outcome)
            }
            start({ settle(LoadOutcome.READY) }, { settle(LoadOutcome.FAILED) })
        }
    } ?: LoadOutcome.TIMED_OUT
