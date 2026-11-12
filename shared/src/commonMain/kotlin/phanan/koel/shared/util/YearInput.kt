package phanan.koel.shared.util

/** The album year field: digits only, at most four of them, empty meaning no year. */
object YearInput {
    fun sanitized(text: String): String = text.filter { it in '0'..'9' }.take(4)

    fun value(text: String): Int? = sanitized(text).toIntOrNull()
}
