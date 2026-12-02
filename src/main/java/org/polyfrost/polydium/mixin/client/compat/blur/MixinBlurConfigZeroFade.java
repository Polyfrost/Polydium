package org.polyfrost.polydium.mixin.client.compat.blur;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "eu.midnightdust.blur.config.BlurConfig", remap = false)
public abstract class MixinBlurConfigZeroFade {
}
