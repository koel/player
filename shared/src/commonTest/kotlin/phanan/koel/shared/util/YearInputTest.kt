package phanan.koel.shared.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YearInputTest {
    @Test
    fun keepsFourDigitsAtMost() {
        assertEquals("1988", YearInput.sanitized("19a88"))
        assertEquals("2019", YearInput.sanitized("20190"))
        assertEquals(1985, YearInput.value(" 1985 "))
        assertNull(YearInput.value("abc"))
        assertNull(YearInput.value(""))
    }

    @Test
    fun takesOnlyAsciiDigits() {
        assertEquals("19", YearInput.sanitized("19٨٨"))
    }
}
