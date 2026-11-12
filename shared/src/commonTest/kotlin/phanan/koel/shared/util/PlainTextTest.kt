package phanan.koel.shared.util

import kotlin.test.Test
import kotlin.test.assertEquals

class PlainTextTest {
    @Test
    fun turnsHtmlIntoPlainParagraphs() {
        assertEquals(
            "a-ha is a \"Norwegian\" band.\n\nIt's from Oslo & more.",
            "<p>a-ha is a &quot;Norwegian&quot; <b>band</b>.</p><br/>\n<br>It&#39;s from Oslo &amp; more.".plainText,
        )
    }

    @Test
    fun dropsLinksButKeepsTheirText() {
        assertEquals("Read more on Last.fm", """Read more on <a href="https://last.fm">Last.fm</a>""".plainText)
    }

    @Test
    fun keepsAnEscapedEntityAsWritten() {
        assertEquals("Tom &quot;n&quot; Jerry", "Tom &amp;quot;n&amp;quot; Jerry".plainText)
    }
}
