package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.polyfrost.polydium.client.perf.AtlasUploadMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class MixinAtlasUploadMemory extends AbstractTexture {
    @Shadow
    private List<TextureAtlasSprite> sprites;

    @Shadow
    private int width;

    @Shadow
    private int height;

    @Shadow
    private int mipLevelCount;

    @Inject(method = "createTexture", at = @At("HEAD"))
    private void polydium$retireOldAtlas(int newWidth, int newHeight, int newMipLevel, CallbackInfo ci) {
        if (this.texture == null || AtlasUploadMemory.atlasBytes(this.width, this.height, this.mipLevelCount) < AtlasUploadMemory.RELEASE_BYTES) {
            return;
        }
        //? if >= 26.2 {
        this.releaseTextures();
        //?} else
        /*this.close();*/
        AtlasUploadMemory.retire();
    }

    @WrapMethod(method = "uploadInitialContents")
    private void polydium$uploadInBatches(Operation<Void> original) {
        List<TextureAtlasSprite> all = this.sprites;
        List<List<TextureAtlasSprite>> batches = AtlasUploadMemory.batches(all, this.mipLevelCount);
        if (batches.size() <= 1) {
            original.call();
            return;
        }
        try {
            for (int i = 0; i < batches.size(); i++) {
                if (i > 0) {
                    AtlasUploadMemory.submit();
                }
                this.sprites = batches.get(i);
                original.call();
            }
        } finally {
            this.sprites = all;
        }
    }
}
//?}
