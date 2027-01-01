package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import java.util.Optional;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteContents.class)
public abstract class MixinSpriteContentsInvisibleHoles {
    /** Every translucent terrain shader discards these: Sodium's and 26.1's below 0.01, newer vanilla's below 0.1. */
    @Unique
    private static final int MAX_INVISIBLE_ALPHA = 2;
    /** The highest alpha that vanilla's translucent terrain shader discards since 26.2. */
    @Unique
    private static final int MAX_FAINT_ALPHA = 25;

    @Shadow
    @Final
    private MipmapStrategy mipmapStrategy;

    @Shadow
    @Final
    private Transparency transparency;

    // The cutout layer only looks right at a distance when the mip levels keep the alpha coverage, so faces may only move there on these sprites.
    @Unique
    private boolean polydium$cutoutMips;

    @Unique
    private Transparency polydium$faceTransparency = Transparency.NONE;

    @Inject(method = "<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V", at = @At("TAIL"))
    private void polydium$scanHoles(CallbackInfo ci, @Local(argsOnly = true) NativeImage image, @Local(argsOnly = true, ordinal = 0) Optional<AnimationMetadataSection> animation) {
        boolean interpolated = animation.isPresent() && animation.get().interpolatedFrames();
        if (this.transparency.hasTranslucent() && !interpolated) {
            if (this.mipmapStrategy == MipmapStrategy.AUTO)
                this.polydium$cutoutMips = this.transparency.hasTransparent() || polydium$hasOnlyHoles(image);
            else
                this.polydium$cutoutMips = this.mipmapStrategy != MipmapStrategy.MEAN;
        }
        this.polydium$faceTransparency = this.polydium$ignoreInvisible(this.transparency, image, 0, 0, image.getWidth(), image.getHeight());
    }

    @ModifyExpressionValue(method = "increaseMipLevel", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/texture/SpriteContents;transparency:Lcom/mojang/blaze3d/platform/Transparency;"))
    private Transparency polydium$keepMipCoverage(Transparency transparency) {
        return this.polydium$cutoutMips ? Transparency.TRANSPARENT_AND_TRANSLUCENT : transparency;
    }

    @ModifyExpressionValue(method = "computeTransparency", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/texture/SpriteContents;transparency:Lcom/mojang/blaze3d/platform/Transparency;"))
    private Transparency polydium$wholeSpriteFace(Transparency transparency) {
        return this.polydium$faceTransparency;
    }

    @WrapOperation(method = "computeTransparency", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;computeTransparency(IIII)Lcom/mojang/blaze3d/platform/Transparency;"))
    private Transparency polydium$partialFace(NativeImage image, int x0, int y0, int x1, int y1, Operation<Transparency> original) {
        return this.polydium$ignoreInvisible(original.call(image, x0, y0, x1, y1), image, x0, y0, x1, y1);
    }

    @Unique
    private Transparency polydium$ignoreInvisible(Transparency transparency, NativeImage image, int x0, int y0, int x1, int y1) {
        if (!this.polydium$cutoutMips || !transparency.hasTranslucent())
            return transparency;

        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int alpha = ARGB.alpha(image.getPixel(x, y));
                if (alpha > MAX_INVISIBLE_ALPHA && alpha != 255)
                    return transparency;
            }
        }
        return Transparency.TRANSPARENT;
    }

    @Unique
    private static boolean polydium$hasOnlyHoles(NativeImage image) {
        boolean holes = false;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int alpha = ARGB.alpha(image.getPixel(x, y));
                if (alpha > MAX_FAINT_ALPHA && alpha != 255)
                    return false;
                holes |= alpha <= MAX_INVISIBLE_ALPHA;
            }
        }
        return holes;
    }
}
//?}
