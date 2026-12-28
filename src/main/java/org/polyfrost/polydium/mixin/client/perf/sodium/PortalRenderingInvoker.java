package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.8 {
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "qouteall.imm_ptl.core.render.context_management.PortalRendering", remap = false)
public interface PortalRenderingInvoker {
    @Invoker("isRendering")
    static boolean polydium$isRendering() {
        throw new AssertionError();
    }
}
//?}
