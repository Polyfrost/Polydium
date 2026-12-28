package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.polyfrost.polydium.client.perf.OpaqueSkins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

// Before the pixels are uploaded: from 26.4 on they are not kept
@Mixin(SkinTextureDownloader.class)
public abstract class MixinOpaqueSkinDownload {
    @Inject(method = "registerTextureInManager", at = @At("HEAD"))
    private void polydium$checkAlpha(ClientAsset.Texture texture, NativeImage contents, CallbackInfoReturnable<CompletableFuture<ClientAsset.Texture>> cir) {
        OpaqueSkins.downloaded(texture.texturePath(), contents);
    }
}
//?}
