package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if < 26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.objectweb.asm.Opcodes;
*///?}
//? if >= 1.21.5 && < 26.1 {
/*import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
*///?}

@Mixin(Minecraft.class)
public abstract class MixinHideReloadOverlayFrame {
    //? if >= 26.1 {
    @WrapWithCondition(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;renderFrame(Z)V"), require = 1)
    private boolean polydium$holdFrame(Minecraft instance, boolean advanceGameTime) {
        return !HiddenReloadOverlay.holdsFrame();
    }
    //?} else {
    /*@ModifyExpressionValue(method = "runTick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;noRender:Z", opcode = Opcodes.GETFIELD), require = 1)
    private boolean polydium$holdFrame(boolean noRender) {
        return noRender || HiddenReloadOverlay.holdsFrame();
    }

    //? if >= 1.21.5 {
    /^@WrapWithCondition(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;ILcom/mojang/renderpearl/api/textures/GpuTexture;D)V"), require = 1)
    private boolean polydium$keepHeldFrame(CommandEncoder encoder, GpuTexture colorTexture, int clearColor, GpuTexture depthTexture, double clearDepth) {
        return !HiddenReloadOverlay.holdsFrame();
    }
    ^///?} else {
    /^@WrapWithCondition(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V"), require = 1)
    private boolean polydium$keepHeldFrame(int mask, boolean getError) {
        return !HiddenReloadOverlay.holdsFrame();
    }
    ^///?}
    *///?}
}
