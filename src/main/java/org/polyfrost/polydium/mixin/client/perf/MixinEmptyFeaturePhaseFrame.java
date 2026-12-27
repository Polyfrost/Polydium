package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
//? if >= 26.3
import net.minecraft.client.renderer.oit.OitStage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(FeatureRenderDispatcher.PreparedFrame.class)
public class MixinEmptyFeaturePhaseFrame {
    @Shadow
    @Final
    private Map<FeatureRenderPhase<?>, List<?>> groupsByPhase;

    //? if >= 26.3 {
    @Inject(method = "executePhase(Lnet/minecraft/client/renderer/feature/phase/FeatureRenderPhase;Lnet/minecraft/client/renderer/feature/FeatureFrameContext;Lnet/minecraft/client/renderer/oit/OitStage;Lcom/mojang/renderpearl/api/commands/RenderPass;)V", at = @At("HEAD"), cancellable = true)
    private void polydium$skipPhaseWithoutGroups(FeatureRenderPhase<?> phase, FeatureFrameContext context, OitStage stage, RenderPass renderPass, CallbackInfo ci) {
        if (!this.groupsByPhase.containsKey(phase)) {
            ci.cancel();
        }
    }
    //?} else {
    /*@Inject(method = "executePhase", at = @At("HEAD"), cancellable = true)
    private void polydium$skipPhaseWithoutGroups(FeatureRenderPhase<?> phase, FeatureFrameContext context, CallbackInfo ci) {
        if (!this.groupsByPhase.containsKey(phase)) {
            ci.cancel();
        }
    }
    *///?}
}
//?}
