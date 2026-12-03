package phanan.koel.shared.ui

/**
 * The shelves on Home, in koel web's default order. [id]s are what the server stores in the
 * user's `home_blocks_order` preference.
 */
enum class HomeBlock(val id: String, val title: String) {
    RECENTLY_ADDED_ALBUMS("recently-added-albums", "Latest Albums"),
    SIMILAR_SONGS("similar-songs", "You Might Also Like"),
    MOST_PLAYED_ALBUMS("most-played-albums", "Top Albums"),
    MOST_PLAYED_SONGS("most-played-songs", "Most Played"),
    MOST_PLAYED_ARTISTS("most-played-artists", "Top Artists"),
    RECENTLY_ADDED_SONGS("recently-added-songs", "New Songs"),
    RECENTLY_ADDED_ARTISTS("recently-added-artists", "New Artists"),
    LEAST_PLAYED_SONGS("least-played-songs", "Hidden Gems"),
    RANDOM_SONGS("random-songs", "Random Songs"),
    RANDOM_ALBUMS("random-albums", "Random Albums"),
    RANDOM_ARTISTS("random-artists", "Random Artists"),
    ;

    companion object {
        /** Blocks named in [savedOrder] come first, in that order; the rest keep their default order. */
        fun ordered(savedOrder: List<String>): List<HomeBlock> =
            entries.sortedBy { block -> savedOrder.indexOf(block.id).takeIf { it >= 0 } ?: (savedOrder.size + block.ordinal) }
    }
}
