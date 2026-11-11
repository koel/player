package phanan.koel.shared.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppPhaseTest {
    @Test
    fun reconnectsOnItsOwnWithoutAConnectionOrWithoutTheScreen() {
        assertTrue(AppPhase.NO_CONNECTION.reconnectsOnceOnline(isScreenShown = true))
        assertTrue(AppPhase.NO_CONNECTION.reconnectsOnceOnline(isScreenShown = false))
        assertTrue(AppPhase.OFFLINE.reconnectsOnceOnline(isScreenShown = false))
    }

    @Test
    fun leavesReconnectingFromDownloadsToThePhoneUser() {
        assertFalse(AppPhase.OFFLINE.reconnectsOnceOnline(isScreenShown = true))
        assertFalse(AppPhase.MAIN.reconnectsOnceOnline(isScreenShown = false))
        assertFalse(AppPhase.LOGIN.reconnectsOnceOnline(isScreenShown = false))
    }

    @Test
    fun onlyTheOfflinePhasesWorkWithoutTheServer() {
        assertEquals(setOf(AppPhase.OFFLINE, AppPhase.NO_CONNECTION), AppPhase.entries.filter { it.isWithoutServer }.toSet())
    }
}
