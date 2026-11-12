package phanan.koel.shared.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayQueueTest {
    private fun queue(vararg ids: String, current: String? = null) = PlayQueue().apply {
        replace(ids.toList())
        currentId = current
    }

    @Test
    fun insertsAfterTheCurrentItemKeepingTheCurrentOneInPlace() {
        val queue = queue("a", "b", "c", "d", current = "b")

        assertTrue(queue.insertAfterCurrent(listOf("d", "b", "a", "d")))

        assertEquals(listOf("b", "d", "a", "c"), queue.ids)
    }

    @Test
    fun insertsAtTheTopWithoutACurrentItem() {
        val queue = queue("a", "b")

        queue.insertAfterCurrent(listOf("c"))

        assertEquals(listOf("c", "a", "b"), queue.ids)
    }

    @Test
    fun movingOnlyTheCurrentItemChangesNothing() {
        val queue = queue("a", "b", current = "a")

        assertFalse(queue.insertAfterCurrent(listOf("a")))
        assertFalse(queue.moveToBottom(listOf("a")))
        assertEquals(listOf("a", "b"), queue.ids)
    }

    @Test
    fun movesToTheBottomInOrder() {
        val queue = queue("a", "b", "c", current = "a")

        queue.moveToBottom(listOf("b", "x", "a"))

        assertEquals(listOf("a", "c", "b", "x"), queue.ids)
    }

    @Test
    fun removingOutOfRangeChangesNothing() {
        val queue = queue("a")

        assertFalse(queue.removeAt(1))
        assertTrue(queue.removeAt(0))
        assertEquals(emptyList(), queue.ids)
    }

    @Test
    fun movesToTheDropPositionBeforeTheMove() {
        val queue = queue("a", "b", "c")

        queue.move(0, 2)
        assertEquals(listOf("b", "a", "c"), queue.ids)

        queue.move(2, 0)
        assertEquals(listOf("c", "b", "a"), queue.ids)
    }

    @Test
    fun theCurrentItemCanFallOutOfTheQueue() {
        val queue = queue("a", "b", current = "a")

        queue.removeAt(0)

        assertEquals("a", queue.currentId)
        assertEquals(-1, queue.currentIndex)
        assertNull(queue.nextIndex(RepeatMode.ALL))
        assertNull(queue.previousIndex(RepeatMode.ALL))
    }

    @Test
    fun wrapsAroundOnlyWhenRepeatingAll() {
        val atEnd = queue("a", "b", current = "b")
        val atStart = queue("a", "b", current = "a")

        assertNull(atEnd.nextIndex(RepeatMode.NONE))
        assertEquals(0, atEnd.nextIndex(RepeatMode.ALL))
        assertNull(atStart.previousIndex(RepeatMode.ONE))
        assertEquals(1, atStart.previousIndex(RepeatMode.ALL))
        assertEquals(1, atStart.nextIndex(RepeatMode.NONE))
        assertEquals(0, atEnd.previousIndex(RepeatMode.NONE))
    }
}
