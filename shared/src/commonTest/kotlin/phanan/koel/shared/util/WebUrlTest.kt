package phanan.koel.shared.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebUrlTest {
    @Test
    fun acceptsHttpAndHttpsAddressesWithAHost() {
        assertTrue("https://example.com/feed.xml".isWebUrl)
        assertTrue(" http://radio.example.com:8000/stream ".isWebUrl)
        assertTrue("HTTPS://Example.com".isWebUrl)
        assertTrue("https://user@example.com/feed?format=rss#top".isWebUrl)
        assertTrue("http://[::1]:8000/stream".isWebUrl)
    }

    @Test
    fun rejectsEverythingElse() {
        assertFalse("example.com/feed".isWebUrl)
        assertFalse("ftp://example.com".isWebUrl)
        assertFalse("https://".isWebUrl)
        assertFalse("".isWebUrl)
        assertFalse("https:///feed".isWebUrl)
        assertFalse("not a url".isWebUrl)
        assertFalse("https://example .com".isWebUrl)
    }
}

class PluralizingTest {
    @Test
    fun pluralizesCounts() {
        assertEquals("1 song", pluralized(1, "song"))
        assertEquals("3 songs", pluralized(3, "song"))
        assertEquals("0 episodes", pluralized(0, "episode"))
    }
}
