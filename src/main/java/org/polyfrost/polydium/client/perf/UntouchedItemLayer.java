package org.polyfrost.polydium.client.perf;

//? if >= 1.21.4 {
import net.minecraft.client.renderer.item.ItemStackRenderState;

public final class UntouchedItemLayer {
    @SuppressWarnings("MutablePublicArray") // shared sentinel array; nothing writes to it
    public static final ItemStackRenderState.LayerRenderState[] LAYERS = {new ItemStackRenderState().new LayerRenderState()};

    private UntouchedItemLayer() {
    }
}
//?}
