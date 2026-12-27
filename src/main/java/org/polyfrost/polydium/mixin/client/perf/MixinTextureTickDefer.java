package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
//? if >= 26.4 {
import net.minecraft.client.resources.model.sprite.AtlasManager;
//?} else {
/*import net.minecraft.client.renderer.texture.TextureManager;
*///?}
import org.polyfrost.polydium.client.perf.TextureTickDefer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinTextureTickDefer {
    @Unique
    private @Nullable Operation<Void> polydium$textureTick;

    @Unique
    private @Nullable Object polydium$textureTickTarget;

    @Inject(method = "runTick", at = @At("HEAD"))
    private void polydium$runDeferredTextureTick(boolean advanceGameTime, CallbackInfo ci) {
        Operation<Void> tick = this.polydium$textureTick;
        if (TextureTickDefer.takePending() && tick != null)
            tick.call(this.polydium$textureTickTarget);
    }

    //? if >= 26.4 {
    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/sprite/AtlasManager;tick()V"))
    private void polydium$deferTextureTick(AtlasManager manager, Operation<Void> original) {
    //?} else if >= 1.21.11 {
    /*@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;tick()V"))
    private void polydium$deferTextureTick(TextureManager manager, Operation<Void> original) {
    *///?} else {
    /*@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;tick()V"))
    private void polydium$deferTextureTick(TextureManager manager, Operation<Void> original) {
    *///?}
        if (TextureTickDefer.atTick())
            original.call(manager);
        this.polydium$textureTick = original;
        this.polydium$textureTickTarget = manager;
    }
}
