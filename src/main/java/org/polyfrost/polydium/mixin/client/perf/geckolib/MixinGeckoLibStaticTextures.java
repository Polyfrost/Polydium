package org.polyfrost.polydium.mixin.client.perf.geckolib;

//? if >= 1.21.11 && < 26.4 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.util.Optional;

// GeckoLib decodes every texture once to see if it is animated, then vanilla decodes it again. The metadata alone answers that.
@Mixin(value = TextureManager.class, priority = 2500)
public abstract class MixinGeckoLibStaticTextures {
    @Shadow
    @Final
    private ResourceManager resourceManager;

    //? if >= 26.1 {
    @TargetHandler(mixin = "com.geckolib.mixin.client.TextureManagerMixin", name = "geckolib$replaceAnimatableTexture")
    //?} else {
    /^@TargetHandler(mixin = "software.bernie.geckolib.mixin.client.TextureManagerMixin", name = "geckolib$replaceAnimatableTexture")
    ^///?}
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$skipStaticTexture(Identifier location, Operation<SimpleTexture> original, CallbackInfoReturnable<SimpleTexture> cir) {
        try {
            Optional<Resource> resource = this.resourceManager.getResource(location);
            if (resource.isPresent() && resource.get().metadata().getSection(AnimationMetadataSection.TYPE).isPresent()) return;
        } catch (IOException | RuntimeException e) {
            return;
        }
        cir.setReturnValue(original.call(location));
    }
}
*///?}
