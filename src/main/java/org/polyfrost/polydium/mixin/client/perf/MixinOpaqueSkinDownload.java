package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.4 {
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.polyfrost.polydium.client.perf.OpaqueSkins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SkinTextureDownloader.class)
public abstract class MixinOpaqueSkinDownload {
    @Inject(method = "lambda$registerTextureInManager$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;registerProvider(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/renderer/texture/TextureProvider;)V", shift = At.Shift.AFTER))
    private void polydium$markSkin(CallbackInfoReturnable<ClientAsset.Texture> cir, @Local(argsOnly = true) ClientAsset.Texture texture, @Local(argsOnly = true) NativeImage contents) {
        OpaqueSkins.mark(texture.texturePath(), contents);
    }
}
//?}
