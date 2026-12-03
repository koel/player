package phanan.koel.shared.stores

/** Holds the signed-in user's data, which is cleared on logout. A class, as an interface can't keep [reset] internal. */
abstract class Resettable internal constructor() {
    internal abstract fun reset()
}
