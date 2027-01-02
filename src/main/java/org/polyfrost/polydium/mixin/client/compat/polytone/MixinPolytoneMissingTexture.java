package org.polyfrost.polydium.mixin.client.compat.polytone;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "net.mehvahdjukaar.polytone.content.block.BlockPropertiesManager",
    "net.mehvahdjukaar.polytone.content.colormap.ColormapsManager",
    "net.mehvahdjukaar.polytone.content.dimension.DimensionEffectsManager",
    "net.mehvahdjukaar.polytone.content.fluid.FluidPropertiesManager",
    "net.mehvahdjukaar.polytone.content.item.ItemModifiersManager",
    "net.mehvahdjukaar.polytone.content.particle.modifiers.ParticleModifiersManager"
}, remap = false)
public abstract class MixinPolytoneMissingTexture {
    @Unique
    private static final Logger polydium$LOGGER = LogUtils.getLogger();
    @Unique
    private boolean polydium$textureMissing;

    @WrapOperation(
            method = "parseWithLevel",
            at = @At(value = "INVOKE", target = "Lnet/mehvahdjukaar/polytone/common/companion/ContentTextures;fill", remap = false),
            remap = false, require = 0)
    private void polydium$catchMissingTexture(@Coerce Object companions, @Coerce Object textures, @Coerce Object id,
                                              Object content, boolean strict, Operation<Void> original) {
        polydium$textureMissing = false;
        try {
            original.call(companions, textures, id, content, strict);
        } catch (IllegalStateException e) {
            polydium$textureMissing = true;
            polydium$LOGGER.error("Polytone file {} is missing a texture: {}", id, e.getMessage());
        }
    }

    @Inject(method = "addModifier", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void polydium$skipUntextured(CallbackInfo ci) {
        if (polydium$textureMissing) {
            polydium$textureMissing = false;
            ci.cancel();
        }
    }
}
