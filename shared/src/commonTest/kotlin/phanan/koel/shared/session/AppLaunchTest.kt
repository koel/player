package phanan.koel.shared.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppLaunchTest {
    init {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    private val steps = FakeSteps()
    private val launch = AppLaunch(steps)

    @Test
    fun goesStraightToNoConnectionWithoutAsking() = runTest {
        steps.connections = mutableListOf(false)

        launch.launch()

        assertEquals(AppPhase.NO_CONNECTION, launch.phase.value)
        assertEquals(0, steps.userFetches)
    }

    @Test
    fun loadsForALoggedInUserAndAsksForALoginOtherwise() = runTest {
        launch.launch()
        assertEquals(AppPhase.LOADING, launch.phase.value)

        val loggedOut = AppLaunch(FakeSteps().apply { isLoggedIn = false })
        loggedOut.launch()
        assertEquals(AppPhase.LOGIN, loggedOut.phase.value)
    }

    @Test
    fun keepsLoadingWhenTheServerFailsWhileStillOnline() = runTest {
        steps.userFailure = IllegalStateException("server down")

        launch.launch()

        assertEquals(AppPhase.LOADING, launch.phase.value)
    }

    @Test
    fun showsNoConnectionWhenTheConnectionDropsDuringTheUserCheck() = runTest {
        steps.connections = mutableListOf(true, false)
        steps.userFailure = IllegalStateException("network lost")

        launch.launch()

        assertEquals(AppPhase.NO_CONNECTION, launch.phase.value)
    }

    @Test
    fun callersShareOneLaunch() = runTest {
        steps.userGate = CompletableDeferred()

        val first = async(start = CoroutineStart.UNDISPATCHED) { launch.launch() }
        val second = async(start = CoroutineStart.UNDISPATCHED) { launch.launch() }
        steps.userGate?.complete(Unit)
        first.await()
        second.await()

        assertEquals(1, steps.userFetches)
    }

    @Test
    fun aLaunchFinishingLateDoesNotUndoAnotherMove() = runTest {
        steps.userGate = CompletableDeferred()

        val launching = async(start = CoroutineStart.UNDISPATCHED) { launch.launch() }
        launch.goOffline()
        steps.userGate?.complete(Unit)
        launching.await()

        assertEquals(AppPhase.OFFLINE, launch.phase.value)
    }

    @Test
    fun loadsTheLibraryAndShowsTheMainScreen() = runTest {
        launch.didLogIn()
        steps.hasConfirmedUser = true

        launch.loadData()

        assertEquals(AppPhase.MAIN, launch.phase.value)
        assertEquals(0, steps.userFetches)
        assertEquals(1, steps.loads)
    }

    @Test
    fun asksForALoginWhenTheServerNoLongerKnowsTheUser() = runTest {
        launch.didLogIn()
        steps.isLoggedIn = false

        launch.loadData()

        assertEquals(AppPhase.LOGIN, launch.phase.value)
        assertEquals(0, steps.loads)
    }

    @Test
    fun loggingOutCancelsALoadInProgress() = runTest {
        launch.didLogIn()
        steps.loadGate = CompletableDeferred()

        val loading = async(start = CoroutineStart.UNDISPATCHED) { runCatching { launch.loadData() } }
        launch.logOut()
        steps.loadGate?.complete(Unit)

        assertTrue(loading.await().isFailure)
        assertEquals(AppPhase.LOGIN, launch.phase.value)
    }

    @Test
    fun loggingOutCancelsALaunchInProgress() = runTest {
        steps.userGate = CompletableDeferred()

        val launching = async(start = CoroutineStart.UNDISPATCHED) { runCatching { launch.launch() } }
        launch.logOut()
        steps.userGate?.complete(Unit)

        assertTrue(launching.await().isFailure)
        assertEquals(AppPhase.LOGIN, launch.phase.value)
    }

    @Test
    fun withoutAScreenLaunchesAndLoadsByItself() = runTest {
        steps.isScreenShown = false

        launch.launchWithoutScreen()

        assertEquals(AppPhase.MAIN, launch.phase.value)
    }

    @Test
    fun withoutAScreenFallsBackToDownloadsWhenLoadingFails() = runTest {
        steps.isScreenShown = false
        steps.loadFailure = IllegalStateException("server down")

        launch.launchWithoutScreen()

        assertEquals(AppPhase.OFFLINE, launch.phase.value)
    }

    @Test
    fun withAScreenLeavesAFailedLoadToTheLoadingScreen() = runTest {
        steps.loadFailure = IllegalStateException("server down")

        launch.launchWithoutScreen()

        assertEquals(AppPhase.LOADING, launch.phase.value)
    }

    @Test
    fun withoutAScreenRetriesTheServerFromDownloadsWhenOnline() = runTest {
        steps.isScreenShown = false
        launch.goOffline()

        launch.launchWithoutScreen()

        assertEquals(AppPhase.MAIN, launch.phase.value)
    }

    @Test
    fun withoutAScreenStaysOnDownloadsWhileOffline() = runTest {
        steps.isScreenShown = false
        steps.connections = mutableListOf(false)
        launch.goOffline()

        launch.launchWithoutScreen()

        assertEquals(AppPhase.OFFLINE, launch.phase.value)
        assertEquals(0, steps.loads)
    }

    @Test
    fun withAScreenLeavesDownloadsAlone() = runTest {
        launch.goOffline()

        launch.launchWithoutScreen()

        assertEquals(AppPhase.OFFLINE, launch.phase.value)
        assertEquals(0, steps.loads)
    }

    @Test
    fun reconnectingWithAScreenHandsTheLaunchToIt() = runTest {
        steps.connections = mutableListOf(false)
        launch.launch()

        launch.reconnectIfStranded(isOnline = true)

        assertEquals(AppPhase.LAUNCHING, launch.phase.value)
        assertEquals(0, steps.userFetches)
    }

    @Test
    fun reconnectingWithoutAScreenLoadsByItself() = runTest {
        steps.isScreenShown = false
        launch.goOffline()

        launch.reconnectIfStranded(isOnline = true)

        assertEquals(AppPhase.MAIN, launch.phase.value)
    }

    @Test
    fun staysStrandedWhileOffline() = runTest {
        steps.connections = mutableListOf(false)
        launch.launch()

        launch.reconnectIfStranded(isOnline = false)

        assertEquals(AppPhase.NO_CONNECTION, launch.phase.value)
    }

    private class FakeSteps : LaunchSteps {
        override var isScreenShown = true
        override var hasConfirmedUser = false
        var isLoggedIn = true

        /** Answers in turn, the last one repeating. */
        var connections = mutableListOf(true)
        var userFailure: Exception? = null
        var loadFailure: Exception? = null
        var userGate: CompletableDeferred<Unit>? = null
        var loadGate: CompletableDeferred<Unit>? = null
        var userFetches = 0
        var loads = 0

        override suspend fun prepareLaunch() {}

        override suspend fun hasConnection(): Boolean =
            if (connections.size > 1) connections.removeAt(0) else connections.single()

        override suspend fun fetchUser(): Boolean {
            userFetches++
            userGate?.await()
            userFailure?.let { throw it }
            return isLoggedIn
        }

        override suspend fun loadData() {
            loads++
            loadGate?.await()
            loadFailure?.let { throw it }
        }
    }
}
