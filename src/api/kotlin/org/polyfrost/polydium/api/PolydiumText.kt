package org.polyfrost.polydium.api

/**
 * Tells mods that cache text when to start over.
 */
public object PolydiumText {
    // the game loads fonts on the render thread, but Fontrast's config can change on another
    @Volatile private var generation = 0

    /**
     * A counter that goes up whenever text may look or measure differently: after fonts are loaded, after a font option such as Force
     * Unicode Font changes, and after Fontrast's config changes. Anything cached under another value, such as widths or glyphs, is outdated.
     *
     * Only compare it for equality, since one change can raise it more than once. It can be read from any thread and at any time, and is
     * cheap enough to read several times per frame.
     */
    @JvmStatic public fun generation(): Int = generation

    internal fun advance() {
        generation++
    }
}
