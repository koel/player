package phanan.koel.shared.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class HomeBlockTest {
    private val homeBlocks = HomeBlock.entries

    @Test
    fun keepsTheDefaultOrderWithoutAPreference() {
        assertEquals(homeBlocks, HomeBlock.ordered(emptyList()))
    }

    @Test
    fun putsSavedBlocksFirstAndKeepsTheRestInDefaultOrder() {
        val ordered = HomeBlock.ordered(listOf("random-artists", "most-played-songs"))

        assertEquals(listOf(HomeBlock.RANDOM_ARTISTS, HomeBlock.MOST_PLAYED_SONGS), ordered.take(2))
        assertEquals(homeBlocks - HomeBlock.RANDOM_ARTISTS - HomeBlock.MOST_PLAYED_SONGS, ordered.drop(2))
    }

    @Test
    fun ignoresUnknownIds() {
        assertEquals(homeBlocks, HomeBlock.ordered(listOf("not-a-block")))
        assertEquals(listOf(HomeBlock.RANDOM_SONGS, HomeBlock.RECENTLY_ADDED_ALBUMS), HomeBlock.ordered(listOf("recently-played-songs", "random-songs")).take(2))
    }
}
