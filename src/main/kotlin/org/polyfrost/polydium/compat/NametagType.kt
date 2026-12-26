package org.polyfrost.polydium.compat

//? if < 26.2 {
/*//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
//?} else {
/^import net.minecraft.client.renderer.RenderType
^///?}

interface NametagType {
    fun `polydium$forBackground`(): RenderType

    //? if < 1.21.11
    //fun `polydium$forLetters`(): RenderType

    fun `polydium$setNametagRank`(rank: Int)

    fun `polydium$nametagRank`(): Int
}
*///?}
