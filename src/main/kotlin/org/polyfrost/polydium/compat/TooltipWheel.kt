package org.polyfrost.polydium.compat

/**
 * Tooltip Scroll moves the tooltip before the screen sees the wheel. This holds the move back until the screen
 * has answered, and drops it when the screen used the scroll itself.
 */
object TooltipWheel {
    private val moves = ArrayList<Runnable>(2)
    private var holding = false

    @JvmStatic fun begin() {
        moves.clear()
        holding = true
    }

    /** Returns whether [move] was held back. If not, the caller has to run it. */
    @JvmStatic fun hold(move: Runnable): Boolean = holding && moves.add(move)

    @JvmStatic fun screenAnswered(consumed: Boolean) {
        holding = false
        if (!consumed) moves.forEach(Runnable::run)
        moves.clear()
    }

    @JvmStatic fun end() {
        holding = false
        moves.clear()
    }
}
