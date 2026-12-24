package org.polyfrost.polydium.mixin.client.perf.tiertagger;

//? if >= 1.21.11 {
import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Player;
import org.polyfrost.polydium.compat.TierTaggerNametagCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DisplayRenderer.TextDisplayRenderer.class, priority = 1500)
public abstract class MixinTierTaggerNametagCache {
    @Unique
    //? if >= 26.1 {
    /*private static final String POLYDIUM$TIER_MIXIN = "net.uku3lig.tiertagger.mixin.MixinTextDisplayRenderer";
    *///?} else
    private static final String POLYDIUM$TIER_MIXIN = "com.kevin.tiertagger.mixin.MixinTextDisplayRenderer";

    @TargetHandler(mixin = POLYDIUM$TIER_MIXIN, name = "addTier")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$reuseTier(Display.TextDisplay entity, TextDisplayEntityRenderState state, float partialTick, CallbackInfo tierCi, CallbackInfo ci) {
        if (state.cachedInfo == null || !(entity.getVehicle() instanceof Player player)) {
            return;
        }
        Object cached = TierTaggerNametagCache.cached((TierTaggerNametagCache.Holder) entity, player, player.getUUID(), state.cachedInfo);
        if (cached != null) {
            state.cachedInfo = (Display.TextDisplay.CachedInfo) cached;
            ci.cancel();
        }
    }

    @TargetHandler(mixin = POLYDIUM$TIER_MIXIN, name = "addTier")
    @Inject(method = "@MixinSquared:Handler", at = @At("RETURN"), require = 0, expect = 0)
    private void polydium$storeTier(Display.TextDisplay entity, TextDisplayEntityRenderState state, float partialTick, CallbackInfo tierCi, CallbackInfo ci) {
        TierTaggerNametagCache.store((TierTaggerNametagCache.Holder) entity, state.cachedInfo);
    }
}
//?}
