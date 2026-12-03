package phanan.koel.shared.ui

/** Koel's now-playing animation: five bars rising and falling, frame by frame, as in the Flutter app. */
object NowPlayingBars {
    const val BAR_COUNT = 5

    /** A bar is this many times as wide as the gap after it. */
    const val BAR_TO_GAP_RATIO = 4.0

    /** The indicator's height over its width. */
    const val ASPECT_RATIO = 2.0 / 3

    private const val FRAME_MILLIS = 70L
    private const val FULL_HEIGHT = 64.0

    /** Each frame's bar heights, out of [FULL_HEIGHT]. */
    private val frames = intArrayOf(
        50, 14, 34, 8, 44,
        60, 24, 44, 8, 54,
        60, 32, 54, 18, 64,
        52, 42, 64, 26, 54,
        44, 52, 56, 36, 44,
        34, 60, 46, 44, 34,
        26, 58, 36, 52, 24,
        18, 48, 26, 62, 14,
        10, 40, 16, 58, 4,
        6, 30, 6, 50, 14,
        12, 26, 6, 44, 18,
        24, 12, 22, 32, 34,
        32, 6, 32, 24, 44,
        36, 10, 36, 18, 48,
        44, 20, 46, 10, 58,
        44, 20, 46, 10, 58,
        54, 28, 56, 6, 58,
        62, 38, 62, 16, 48,
        56, 50, 50, 26, 36,
        48, 58, 40, 36, 26,
        38, 60, 30, 44, 16,
        30, 52, 20, 52, 6,
        22, 42, 10, 62, 12,
        14, 32, 8, 58, 22,
        6, 24, 18, 50, 32,
        12, 14, 26, 40, 42,
        20, 4, 36, 32, 52,
        28, 12, 46, 22, 62,
        36, 22, 56, 14, 56,
        46, 30, 62, 6, 46,
        54, 40, 52, 12, 36,
        64, 52, 40, 22, 24,
        56, 60, 30, 30, 14,
        48, 58, 20, 40, 4,
        38, 48, 10, 48, 14,
        30, 40, 8, 58, 24,
        22, 30, 18, 62, 34,
        14, 22, 28, 54, 44,
        4, 12, 38, 44, 54,
        12, 6, 48, 36, 64,
        16, 10, 52, 32, 58,
        24, 20, 62, 22, 48,
        32, 28, 56, 14, 38,
        42, 38, 46, 6, 28,
        52, 50, 34, 14, 16,
        60, 58, 24, 22, 6,
        60, 60, 14, 30, 12,
        50, 50, 4, 40, 22,
        42, 42, 14, 48, 32,
    )

    private val frameCount = frames.size / BAR_COUNT

    /** How long the animation runs before it starts over. */
    val loopMillis: Long = FRAME_MILLIS * frameCount

    /** How tall [bar] is [elapsedMillis] into the animation, from 0 to 1. Paused bars show the first frame. */
    fun height(bar: Int, elapsedMillis: Long): Double {
        val frame = ((elapsedMillis / FRAME_MILLIS) % frameCount).toInt()
        return frames[frame * BAR_COUNT + bar] / FULL_HEIGHT
    }
}
