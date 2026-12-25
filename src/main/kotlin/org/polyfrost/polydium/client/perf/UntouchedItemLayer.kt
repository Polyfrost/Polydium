package org.polyfrost.polydium.client.perf

//? if >= 1.21.4 {
import net.minecraft.client.renderer.item.ItemStackRenderState

object UntouchedItemLayer {
    @JvmField val LAYERS: Array<ItemStackRenderState.LayerRenderState> = arrayOf(ItemStackRenderState().LayerRenderState())
}
//?}
