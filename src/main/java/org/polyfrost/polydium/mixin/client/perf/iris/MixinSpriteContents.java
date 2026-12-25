package org.polyfrost.polydium.mixin.client.perf.iris;

import com.bawnorton.mixinsquared.TargetHandler;
import net.caffeinemc.mods.sodium.api.texture.SpriteUtil;
import net.irisshaders.iris.pbr.texture.PBRSpriteHolder;
import net.irisshaders.iris.pbr.texture.SpriteContentsExtension;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(value = SpriteContents.class, priority = 1500)
public class MixinSpriteContents {
    @Unique
    private static boolean polydium$anyPbrHolder;

    @Inject(method = "getOrCreatePBRHolder", at = @At(value = "NEW", target = "net/irisshaders/iris/pbr/texture/PBRSpriteHolder"), remap = false, require = 0, expect = 0)
    private void polydium$markPbrHolder(CallbackInfoReturnable<PBRSpriteHolder> cir) {
        polydium$anyPbrHolder = true;
    }

    @TargetHandler(mixin = "net.irisshaders.iris.mixin.texture.pbr.MixinSpriteContents", name = "iris$onTailMarkActive")
    @AllowInjector.CancellableInject(reason = "Replaces one Iris handler with a version that skips sprites without PBR data")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$markPbrSpritesActive(CallbackInfo ci) {
        ci.cancel();
        if (!polydium$anyPbrHolder) return;

        PBRSpriteHolder holder = ((SpriteContentsExtension) this).getPBRHolder();
        if (holder == null) return;

        TextureAtlasSprite normal = holder.getNormalSprite();
        TextureAtlasSprite specular = holder.getSpecularSprite();
        if (normal != null) SpriteUtil.INSTANCE.markSpriteActive(normal);
        if (specular != null) SpriteUtil.INSTANCE.markSpriteActive(specular);
    }
}
