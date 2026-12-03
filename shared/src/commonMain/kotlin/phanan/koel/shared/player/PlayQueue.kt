package phanan.koel.shared.player

/** The queued ids and the current one, which may no longer be queued after the queue changed under it. */
internal class PlayQueue {
    var ids: List<String> = emptyList()
        private set

    var currentId: String? = null

    /** -1 when nothing is current, or the current item is no longer queued. */
    val currentIndex: Int get() = currentId?.let(ids::indexOf) ?: -1

    operator fun contains(id: String): Boolean = id in ids

    fun idAt(index: Int): String? = ids.getOrNull(index)

    fun indexOf(id: String): Int = ids.indexOf(id)

    fun replace(ids: List<String>) {
        this.ids = ids
    }

    /** The current item stays where it is; the others go right after it, in order. False when nothing moves. */
    fun insertAfterCurrent(ids: List<String>): Boolean {
        val moved = movable(ids)
        if (moved.isEmpty()) return false

        val remaining = this.ids - moved.toSet()
        val insertAt = (currentId?.let(remaining::indexOf) ?: -1) + 1
        this.ids = remaining.toMutableList().apply { addAll(insertAt, moved) }
        return true
    }

    /** The current item stays where it is; the others go to the end, in order. False when nothing moves. */
    fun moveToBottom(ids: List<String>): Boolean {
        val moved = movable(ids)
        if (moved.isEmpty()) return false

        this.ids = this.ids - moved.toSet() + moved
        return true
    }

    private fun movable(ids: List<String>): List<String> = ids.distinct() - setOfNotNull(currentId)

    /** False when [index] is out of range. */
    fun removeAt(index: Int): Boolean {
        if (index >= ids.size) return false

        ids = ids.toMutableList().apply { removeAt(index) }
        return true
    }

    /** [to] is the drop position before the move, as in a reorderable list. */
    fun move(from: Int, to: Int) {
        val target = if (from < to) to - 1 else to
        ids = ids.toMutableList().apply { add(target, removeAt(from)) }
    }

    fun nextIndex(repeatMode: RepeatMode): Int? {
        if (currentIndex == -1) return null

        return when {
            currentIndex + 1 < ids.size -> currentIndex + 1
            repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    }

    fun previousIndex(repeatMode: RepeatMode): Int? = when {
        currentIndex == -1 -> null
        currentIndex > 0 -> currentIndex - 1
        repeatMode == RepeatMode.ALL -> ids.lastIndex
        else -> null
    }

    fun clear() {
        ids = emptyList()
        currentId = null
    }
}
