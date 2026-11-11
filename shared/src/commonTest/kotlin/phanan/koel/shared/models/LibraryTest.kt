package phanan.koel.shared.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibraryTest {
    @Test
    fun unknownAndVariousArtistsCannotBeBrowsed() {
        assertTrue(Album(id = "1", name = "Hunting High and Low", artistName = "a-ha").hasBrowsableArtist)
        assertFalse(Album(id = "2", name = "Hits", artistName = "Various Artists").hasBrowsableArtist)
        assertFalse(Album(id = "3", name = "Untitled", artistName = "Unknown Artist").hasBrowsableArtist)
    }

    @Test
    fun genresWithoutANameShowAsUnknown() {
        assertEquals("Jazz", Genre(id = "1", name = "Jazz").displayName)
        assertEquals("Unknown Genre", Genre(id = "2", name = "").displayName)
        assertEquals("Unknown Genre", Genre(id = "3", name = "  ").displayName)
    }
}
