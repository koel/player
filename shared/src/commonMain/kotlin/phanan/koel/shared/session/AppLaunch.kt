package phanan.koel.shared.session

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import phanan.koel.shared.onMain

/** What launching asks of the app: its screen, the device's connection, and the server through the core. */
interface LaunchSteps {
    val isScreenShown: Boolean

    val hasConfirmedUser: Boolean

    @Throws(Exception::class)
    suspend fun prepareLaunch()

    @Throws(Exception::class)
    suspend fun hasConnection(): Boolean

    /** False when nobody is logged in or the server rejects the token; throws when the server can't be reached. */
    @Throws(Exception::class)
    suspend fun fetchUser(): Boolean

    @Throws(Exception::class)
    suspend fun loadData()
}

/** Moves the app through its [AppPhase]s, the same way for the phone screen, the car and the widgets. */
class AppLaunch(
    private val steps: LaunchSteps,
    private val scope: CoroutineScope = MainScope(),
) {
    private val phaseState = MutableStateFlow(AppPhase.LAUNCHING)
    val phase: StateFlow<AppPhase> = phaseState.asStateFlow()

    private var launching: Deferred<Unit>? = null
    private var loading: Deferred<Unit>? = null

    /** Callers share one launch, which runs on the launch's own scope so a caller leaving can't cut it short. */
    @Throws(Exception::class)
    suspend fun launch(): Unit = onMain {
        launching.activeOr { checkLogin() }.also { launching = it }.await()
    }

    /** Loads the library and moves on to the main screen, or to the login when the server no longer knows the token. */
    @Throws(Exception::class)
    suspend fun loadData(): Unit = onMain {
        loading.activeOr { loadLibrary() }.also { loading = it }.await()
    }

    /**
     * The car and widgets can start the app with no screen to run the usual launch and library load, so they run
     * them here. While the server fails they get the downloads, and the next call tries the server again.
     */
    @Throws(Exception::class)
    suspend fun launchWithoutScreen(): Unit = onMain {
        if (phaseState.value == AppPhase.LAUNCHING) launch()
        val retriesServer = phaseState.value == AppPhase.OFFLINE && !steps.isScreenShown && steps.hasConnection()
        if (phaseState.value != AppPhase.LOADING && !retriesServer) return@onMain

        try {
            loadData()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            if (phaseState.value == AppPhase.LOADING && !steps.isScreenShown) goOffline()
        }
    }

    /** With a screen, its launch view takes over from [AppPhase.LAUNCHING]; without one, the launch runs here. */
    @Throws(Exception::class)
    suspend fun reconnectIfStranded(isOnline: Boolean): Unit = onMain {
        if (!isOnline || !phaseState.value.reconnectsOnceOnline(steps.isScreenShown)) return@onMain
        reconnect()
        if (!steps.isScreenShown) launchWithoutScreen()
    }

    fun didLogIn() {
        phaseState.value = AppPhase.LOADING
    }

    fun goOffline() {
        phaseState.value = AppPhase.OFFLINE
    }

    fun reconnect() {
        phaseState.value = AppPhase.LAUNCHING
    }

    fun logOut() {
        launching?.cancel()
        loading?.cancel()
        phaseState.value = AppPhase.LOGIN
    }

    private suspend fun checkLogin() {
        steps.prepareLaunch()
        val next = if (steps.hasConnection()) phaseAfterCheckingUser() else AppPhase.NO_CONNECTION
        moveOn(from = AppPhase.LAUNCHING, to = next)
    }

    private suspend fun phaseAfterCheckingUser(): AppPhase = try {
        if (steps.fetchUser()) AppPhase.LOADING else AppPhase.LOGIN
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        if (steps.hasConnection()) AppPhase.LOADING else AppPhase.NO_CONNECTION
    }

    private suspend fun loadLibrary() {
        val startedIn = phaseState.value
        val isLoggedIn = steps.hasConfirmedUser || steps.fetchUser()
        if (isLoggedIn) steps.loadData()
        moveOn(from = startedIn, to = if (isLoggedIn) AppPhase.MAIN else AppPhase.LOGIN)
    }

    /** Leaves [from] only if nothing else, like logging out, has moved the app on in the meantime. */
    private fun moveOn(from: AppPhase, to: AppPhase) {
        if (phaseState.value == from) phaseState.value = to
    }

    private fun <T> Deferred<T>?.activeOr(start: suspend () -> T): Deferred<T> =
        this?.takeIf { it.isActive } ?: scope.async { start() }
}
