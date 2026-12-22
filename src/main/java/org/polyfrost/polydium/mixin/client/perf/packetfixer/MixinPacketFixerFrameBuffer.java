package org.polyfrost.polydium.mixin.client.perf.packetfixer;

import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.network.Varint21FrameDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// PacketFixer swaps in a new direct buffer for every frame and never releases the old one. The vanilla buffer is cleared per frame and grows when needed.
@Mixin(value = Varint21FrameDecoder.class, priority = 1500)
public abstract class MixinPacketFixerFrameBuffer {
    //? if >= 1.21.11 {
    @TargetHandler(mixin = "dev.tonimatas.packetfixer.mixins.Varint21FrameDecoderMixin", name = "packetfixer$checkSize")
    //?} else {
    /*@TargetHandler(mixin = "dev.tonimatas.packetfixer.mixins.v1_20_5_fabric.Varint21FrameDecoderMixin", name = "packetfixer$checkNumber")
    *///?}
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$keepBuffer(CallbackInfo ci) {
        ci.cancel();
    }
}
