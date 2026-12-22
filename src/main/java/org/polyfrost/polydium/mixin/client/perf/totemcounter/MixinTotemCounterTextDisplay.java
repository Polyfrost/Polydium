package org.polyfrost.polydium.mixin.client.perf.totemcounter;

//? if >= 1.21.11 {
import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Player;
import org.polyfrost.polydium.client.perf.TotemCounterPops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(value = DisplayRenderer.TextDisplayRenderer.class, priority = 1500)
public abstract class MixinTotemCounterTextDisplay {
    // Without pops the mod rebuilds the text line by line, then keeps the original
    @TargetHandler(mixin = "net.uku3lig.totemcounter.mixin.MixinTextDisplayRenderer", name = /*? if >= 26.1 {*/"injectCounter"/*?} else {*//*"totemcounter$injectCounter"*//*?}*/)
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$skipWithoutPops(Display.TextDisplay entity, TextDisplayEntityRenderState state, float partialTick, CallbackInfo extract, CallbackInfo ci) {
        Map<?, ?> pops = TotemCounterPops.pops;
        if (pops != null && entity.getVehicle() instanceof Player player && !pops.containsKey(player.getUUID())) ci.cancel();
    }
}
//?}
