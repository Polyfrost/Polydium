package org.polyfrost.polydium.mixin.client.compat.flashback;

//? if >= 26.2 {
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinExportRenderBuffersEndFrame {
    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Unique
    private boolean polydium$renderBuffersEndPending;

    @Inject(method = "render", at = @At("HEAD"))
    private void polydium$endSkippedRenderBuffersFrame(CallbackInfo ci) {
        if (this.polydium$renderBuffersEndPending) {
            this.renderBuffers.endFrame();
        }
        this.polydium$renderBuffersEndPending = true;
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderBuffers;endFrame()V"))
    private void polydium$renderBuffersFrameEnded(CallbackInfo ci) {
        this.polydium$renderBuffersEndPending = false;
    }
}
//?}
