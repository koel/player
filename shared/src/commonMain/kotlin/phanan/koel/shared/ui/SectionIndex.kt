package phanan.koel.shared.ui

/** The items of a name-sorted list that share a first [letter], by their position in the list. */
class LetterSection(val letter: String, val positions: List<Int>)

/** Groups name-sorted lists by first letter for the side index, as Flutter's alphabet scrollbar did. */
object SectionIndex {
    const val MINIMUM_ITEM_COUNT = 100

    fun isShown(itemCount: Int, isSortedByName: Boolean) = isSortedByName && itemCount >= MINIMUM_ITEM_COUNT

    /** "A" to "Z" for names starting with a Latin letter, "#" for anything else. */
    fun letter(name: String): String {
        val first = name.firstOrNull() ?: return "#"
        return if (first in 'a'..'z' || first in 'A'..'Z') first.uppercase() else "#"
    }

    /** Keeps the list's order: each letter's section sits where its first item appeared. */
    fun sections(names: List<String>): List<LetterSection> {
        val grouped = LinkedHashMap<String, MutableList<Int>>()
        names.forEachIndexed { position, name -> grouped.getOrPut(letter(name)) { mutableListOf() }.add(position) }
        return grouped.map { (letter, positions) -> LetterSection(letter, positions) }
    }

    /** Where each letter's first item sits in the list. */
    fun firstPositions(names: List<String>): Map<String, Int> =
        sections(names).associate { it.letter to it.positions.first() }
}
