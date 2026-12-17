package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
//? if >= 26.4 {
import net.minecraft.client.resources.model.sprite.AtlasManager;
//?} else {
/*import net.minecraft.client.renderer.texture.TextureManager;
*///?}
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.TextureTickDefer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinTextureTickDefer {
    // The deferred step runs through the wrapped call so wrappers from other mods inside ours still see it.
    @Unique
    private Operation<Void> polydium$textureTick;

    @Unique
    private Object polydium$textureTickTarget;

    @Inject(method = "runTick", at = @At("HEAD"))
    private void polydium$runDeferredTextureTick(boolean advanceGameTime, CallbackInfo ci) {
        if (TextureTickDefer.takePending())
            this.polydium$textureTick.call(this.polydium$textureTickTarget);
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
        for (int i = TextureTickDefer.atTick(PolydiumToggles.textureTickAfterTick); i > 0; i--)
            original.call(manager);
        this.polydium$textureTick = original;
        this.polydium$textureTickTarget = manager;
    }
}
