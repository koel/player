package phanan.koel.shared.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class NowPlayingBarsTest {
    private fun heights(elapsedMillis: Long) = (0 until NowPlayingBars.BAR_COUNT).map { NowPlayingBars.height(it, elapsedMillis) }

    @Test
    fun theBarsMoveEveryFrameAndLoop() {
        assertNotEquals(heights(0), heights(70))
        assertEquals(heights(0), heights(69))
        assertEquals(heights(0), heights(NowPlayingBars.loopMillis))
    }

    @Test
    fun everyBarStaysWithinTheIndicator() {
        val all = (0 until 49L).flatMap { heights(it * 70) }
        assertTrue(all.all { it > 0 && it <= 1 })
        assertEquals(1.0, all.max())
    }
}
