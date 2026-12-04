/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/mixin/minecraft/MixinCamera.java
 * (below 26.1: branch 1.21.11, mixin/minecraft/MixinGameRenderer.java)
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.minecraft;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Camera;
//?} else {
/*import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}
import org.polyfrost.polydium.mesh.Nvidium;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 26.1 {
@Mixin(Camera.class)
public class MixinCamera {
    @ModifyExpressionValue(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/lang/Math;max(FF)F"
            )
    )
    private float nvidium$modifyDepthFar(float original) {
        if (Nvidium.IS_ENABLED && !Nvidium.VULKAN) {
            return 16 * 512f;
        }
        return original;
    }
}
//?} else {
/*@Mixin(GameRenderer.class)
public class MixinCamera {
    @Inject(method = "getDepthFar()F", at = @At("HEAD"), cancellable = true)
    private void nvidium$modifyDepthFar(CallbackInfoReturnable<Float> cir) {
        if (Nvidium.IS_ENABLED) {
            cir.setReturnValue(16 * 512f);
        }
    }
}
*///?}
