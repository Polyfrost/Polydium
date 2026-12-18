/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3 (targets below 26.1 from branches 1.21.11, 1.21.10, 1.21.5 and 1.21.1),
 * src/main/java/me/cortex/nvidium/mixin/minecraft/MixinFogRenderer.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.minecraft;

import org.polyfrost.polydium.mesh.Nvidium;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
//? if >= 1.21.8 {
import net.minecraft.client.renderer.fog.FogRenderer;
//?} else {
/*import net.minecraft.client.renderer.FogRenderer;
import com.llamalad7.mixinextras.sugar.Local;
*///?}
//? if >= 1.21.4 && < 1.21.8 {
/*import net.minecraft.client.renderer.FogParameters;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?} else if < 1.21.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(FogRenderer.class)
public class MixinFogRenderer {
    //? if >= 1.21.8 {
    @ModifyVariable(
            //? if >= 26.1 {
            method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lnet/minecraft/client/renderer/fog/FogData;",
            //?} else if >= 1.21.11 {
            /*method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lorg/joml/Vector4f;",
            *///?} else
            /*method = "setupFog(Lnet/minecraft/client/Camera;IZLnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lorg/joml/Vector4f;",*/
            at = @At(value = "STORE"),
            ordinal = 2
    )
    private float modifyFogRD(float viewDistance) {
        if (Nvidium.IS_ENABLED && Nvidium.config.region_keep_distance != 32) {
            return Math.max(viewDistance, Nvidium.config.region_keep_distance * 16);
        }
        return viewDistance;
    }

    @ModifyArg(
            //? if >= 26.1 {
            method = "updateBuffer(Lnet/minecraft/client/renderer/fog/FogData;)V",
            //?} else if >= 1.21.11 {
            /*method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lorg/joml/Vector4f;",
            *///?} else
            /*method = "setupFog(Lnet/minecraft/client/Camera;IZLnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lorg/joml/Vector4f;",*/
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"),
            index = 7
    )
    private float clampSkyEnd(float skyEnd) {
        return Nvidium.IS_ENABLED && !Nvidium.VULKAN ? Mth.clamp(skyEnd, 2 * 16, 32 * 16) : skyEnd;
    }
    //?} else {
    /*@ModifyVariable(method = "setupFog", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static float modifyFogRD(float viewDistance) {
        if (Nvidium.IS_ENABLED && Nvidium.config.region_keep_distance != 32) {
            return Math.max(viewDistance, Nvidium.config.region_keep_distance * 16);
        }
        return viewDistance;
    }

    //? if >= 1.21.4 {
    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private static void clampSkyEnd(CallbackInfoReturnable<FogParameters> cir, @Local(argsOnly = true) FogRenderer.FogMode fogMode) {
        if (!Nvidium.IS_ENABLED || fogMode != FogRenderer.FogMode.FOG_SKY) {
            return;
        }

        FogParameters params = cir.getReturnValue();
        float clampedEnd = Mth.clamp(params.end(), 2 * 16, 32 * 16);
        if (clampedEnd != params.end()) {
            cir.setReturnValue(new FogParameters(params.start(), clampedEnd, params.shape(),
                    params.red(), params.green(), params.blue(), params.alpha()));
        }
    }
    //?} else {
    /^@Inject(method = "setupFog", at = @At("RETURN"))
    private static void clampSkyEnd(CallbackInfo ci, @Local(argsOnly = true) FogRenderer.FogMode fogMode) {
        if (Nvidium.IS_ENABLED && fogMode == FogRenderer.FogMode.FOG_SKY) {
            RenderSystem.setShaderFogEnd(Mth.clamp(RenderSystem.getShaderFogEnd(), 2 * 16, 32 * 16));
        }
    }
    ^///?}
    *///?}
}
