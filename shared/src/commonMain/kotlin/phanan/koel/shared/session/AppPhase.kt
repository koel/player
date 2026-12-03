package phanan.koel.shared.session

/** Which stage of launch the app is in. */
enum class AppPhase {
    LAUNCHING,
    NO_CONNECTION,
    LOGIN,
    LOADING,
    MAIN,

    /** Only downloaded songs, after the user chose to keep listening without a connection. */
    OFFLINE,
    ;

    /** Without a connection, only downloaded songs can play. */
    val isWithoutServer: Boolean get() = this == OFFLINE || this == NO_CONNECTION

    /** The phone screen shows its own "Connection restored" prompt while offline. */
    fun reconnectsOnceOnline(isScreenShown: Boolean): Boolean = this == NO_CONNECTION || (this == OFFLINE && !isScreenShown)
}
