package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 && < 1.21.11 {
/*import net.minecraft.client.renderer.RenderStateShard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderStateShard.class)
public interface GuiItemGlintTexturingInvoker {
    @Invoker("setupGlintTexturing")
    static void polydium$setupGlintTexturing(float scale) {
        throw new AssertionError();
    }
}
*///?}
