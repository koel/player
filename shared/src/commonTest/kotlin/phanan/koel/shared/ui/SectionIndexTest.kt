package phanan.koel.shared.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SectionIndexTest {
    @Test
    fun showsOnlyForLongNameSortedLists() {
        assertTrue(SectionIndex.isShown(100, isSortedByName = true))
        assertFalse(SectionIndex.isShown(99, isSortedByName = true))
        assertFalse(SectionIndex.isShown(500, isSortedByName = false))
    }

    @Test
    fun latinLettersGetTheirOwnSectionAndTheRestShareHash() {
        assertEquals("A", SectionIndex.letter("abba"))
        assertEquals("Z", SectionIndex.letter("Zedd"))
        assertEquals("#", SectionIndex.letter("2Pac"))
        assertEquals("#", SectionIndex.letter("Édith Piaf"))
        assertEquals("#", SectionIndex.letter(""))
    }

    @Test
    fun sectionsKeepTheListOrder() {
        val sections = SectionIndex.sections(listOf("Beta", "alpha", "Bravo", "1999", "Apple"))

        assertEquals(listOf("B", "A", "#"), sections.map { it.letter })
        assertEquals(listOf(listOf(0, 2), listOf(1, 4), listOf(3)), sections.map { it.positions })
    }

    @Test
    fun jumpsToEachLettersFirstItem() {
        assertEquals(mapOf("A" to 0, "B" to 2, "#" to 3), SectionIndex.firstPositions(listOf("Abba", "Accept", "Blur", "50 Cent")))
    }
}
