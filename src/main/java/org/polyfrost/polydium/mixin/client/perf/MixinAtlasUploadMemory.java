package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import java.util.List;
//? if < 26.4
//import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.client.perf.AtlasUploadMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
//? if >= 26.4 {
public abstract class MixinAtlasUploadMemory {
//?} else {
/*public abstract class MixinAtlasUploadMemory extends AbstractTexture {
*///?}
    @Shadow
    private List<TextureAtlasSprite> sprites;

    @Shadow
    private int mipLevelCount;

    @Shadow
    public abstract void clearTextureData();

    @Unique
    private boolean polydium$skipAnimation;

    @Inject(method = "createTexture", at = @At("HEAD"))
    private void polydium$retireOldAtlas(int newWidth, int newHeight, int newMipLevel, CallbackInfo ci) {
        if (!AtlasUploadMemory.enabled()) {
            return;
        }
        //? if >= 26.2 && < 26.4 {
        /*this.clearTextureData();
        this.releaseTextures();
        *///?} elif < 26.2 {
        /*this.close();
        *///?}
        AtlasUploadMemory.retire();
    }

    @WrapOperation(method = "upload", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;createAnimationState(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;I)Lnet/minecraft/client/renderer/texture/SpriteContents$AnimationState;"))
    private SpriteContents.@Nullable AnimationState polydium$reserveAnimation(TextureAtlasSprite sprite, GpuBufferSlice ubo, int uboSize, Operation<SpriteContents.AnimationState> original) {
        if (AtlasUploadMemory.enabled()) {
            AtlasUploadMemory.beforeAnimation(sprite, this.mipLevelCount);
        }
        return original.call(sprite, ubo, uboSize);
    }

    @AllowInjector.OriginalCall(reason = "Calls the upload once per sprite batch so each batch's scratch memory can be retired")
    @WrapMethod(method = "uploadInitialContents")
    private void polydium$uploadInBatches(Operation<Void> original) {
        if (!AtlasUploadMemory.enabled()) {
            original.call();
            return;
        }
        List<TextureAtlasSprite> all = this.sprites;
        List<List<TextureAtlasSprite>> batches = AtlasUploadMemory.batches(all, this.mipLevelCount);
        if (batches.isEmpty()) {
            original.call();
            return;
        }
        try {
            for (int i = 0; i < batches.size(); i++) {
                AtlasUploadMemory.beforeUpload(batches.get(i), this.mipLevelCount);
                this.sprites = batches.get(i);
                this.polydium$skipAnimation = i < batches.size() - 1;
                original.call();
            }
        } finally {
            this.sprites = all;
            this.polydium$skipAnimation = false;
        }
    }

    @WrapOperation(method = "uploadInitialContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureAtlas;uploadAnimationFrames()V"))
    private void polydium$animateOnce(TextureAtlas atlas, Operation<Void> original) {
        if (!this.polydium$skipAnimation) {
            original.call(atlas);
        }
    }
}
//?}
