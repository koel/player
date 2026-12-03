package phanan.koel.shared.models

object PlaybackSpeed {
    const val NORMAL = 1.0
    val choices = listOf(0.75, 1.0, 1.25, 1.5, 1.75, 2.0)

    /** "1.0×", "1.25×", as Koel web writes them. */
    fun label(speed: Double): String = "$speed×"
}
