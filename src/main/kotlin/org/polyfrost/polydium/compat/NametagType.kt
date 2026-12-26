package org.polyfrost.polydium.compat

//? if < 26.2 {
/*//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
//?} else {
/^import net.minecraft.client.renderer.RenderType
^///?}

interface NametagType {
    fun `polydium$forBackground`(): RenderType {
        throw UnsupportedOperationException()
    }

    //? if < 1.21.11 {
    /^fun `polydium$forLetters`(): RenderType {
        throw UnsupportedOperationException()
    }
    ^///?}

    fun `polydium$setNametagRank`(rank: Int) {
        throw UnsupportedOperationException()
    }

    fun `polydium$nametagRank`(): Int {
        throw UnsupportedOperationException()
    }
}
*///?}
