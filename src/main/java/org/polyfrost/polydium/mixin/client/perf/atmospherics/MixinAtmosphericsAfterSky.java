package org.polyfrost.polydium.mixin.client.perf.atmospherics;

//? if >= 26.3 && < 26.4 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4fc;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

@Mixin(value = LevelRenderer.class, priority = 1500)
public class MixinAtmosphericsAfterSky {
    @TargetHandler(mixin = "com.beash.atmospherics.mixin.WorldRendererMixin", name = "ambientfog$renderHorizonHazeLayer")
    @WrapMethod(method = "@MixinSquared:Handler", require = 0, expect = 0)
    private void polydium$deferAtmosphericsHaze(GpuBufferSlice fog, SkyRenderState state, CallbackInfo ci, Operation<Void> original) {
        if (SkyFarPlane.hasDeferred() && !SkyFarPlane.isDrawing()) {
            SkyFarPlane.afterSky(original, fog, state, ci);
        } else {
            original.call(fog, state, ci);
        }
    }

    @TargetHandler(mixin = "com.beash.atmospherics.mixin.WorldRendererMixin", name = "ambientfog$renderCometLayer")
    @WrapMethod(method = "@MixinSquared:Handler", require = 0, expect = 0)
    private void polydium$deferAtmosphericsComets(GpuBufferSlice fog, SkyRenderState state, CallbackInfo ci, Operation<Void> original) {
        if (SkyFarPlane.hasDeferred() && !SkyFarPlane.isDrawing()) {
            SkyFarPlane.afterSky(original, fog, state, ci);
        } else {
            original.call(fog, state, ci);
        }
    }

    @WrapOperation(
            method = "ambientfog$drawMesh",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/Optional;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/commands/RenderPass;"),
            require = 0, expect = 0
    )
    private static RenderPass polydium$hostAtmosphericsHaze(CommandEncoder encoder, Supplier<String> label, GpuTextureView color, Optional<Vector4fc> clearColor, GpuTextureView depth, OptionalDouble clearDepth, Operation<RenderPass> original) {
        RenderPass host = SkyFarPlane.hostPass(color, depth);
        return host != null ? host : original.call(encoder, label, color, clearColor, depth, clearDepth);
    }

    @WrapOperation(method = "ambientfog$drawMesh", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;close()V"), require = 0, expect = 0)
    private static void polydium$keepAtmosphericsHazeHost(RenderPass pass, Operation<Void> original) {
        if (!SkyFarPlane.isHosting()) {
            original.call(pass);
        }
    }
}
*///?}
