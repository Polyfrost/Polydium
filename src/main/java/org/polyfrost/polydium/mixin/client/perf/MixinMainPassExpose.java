package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.polyfrost.polydium.client.perf.MainPassSwap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = LevelRenderer.class, priority = 800)
public abstract class MixinMainPassExpose {
    @ModifyVariable(method = "executeSolid", at = @At("TAIL"), argsOnly = true)
    private RenderPass polydium$exposeReopenedPass(RenderPass pass) {
        RenderPass reopened = MainPassSwap.peek();

        return reopened != null ? reopened : pass;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    //? if >= 26.4 {
    @WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender$ImprovedFogTextures;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;Z)V"))
    private void polydium$reclaimReopenedPass(LevelRenderer renderer, ChunkSectionsToRender sections, ChunkSectionsToRender.ImprovedFogTextures fogTextures, FeatureRenderDispatcher.PreparedFrame frame, RenderPass pass, boolean waterMask, Operation<Void> original, @Local LocalRef<RenderPass> mainPass) {
    //?} else {
    /*@WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
    private void polydium$reclaimReopenedPass(LevelRenderer renderer, ChunkSectionsToRender sections, FeatureRenderDispatcher.PreparedFrame frame, RenderPass pass, Operation<Void> original, @Local LocalRef<RenderPass> mainPass) {
    *///?}
        RenderPass reclaimed = MainPassSwap.reclaim(pass);

        if (reclaimed != pass)
            mainPass.set(reclaimed);

        //? if >= 26.4 {
        original.call(renderer, sections, fogTextures, frame, reclaimed, waterMask);
        //?} else
        //original.call(renderer, sections, frame, reclaimed);
    }

    @WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;close()V"))
    private void polydium$closeReclaimedPass(RenderPass pass, Operation<Void> original) {
        original.call(MainPassSwap.reclaim(pass));
    }
}
//?}
