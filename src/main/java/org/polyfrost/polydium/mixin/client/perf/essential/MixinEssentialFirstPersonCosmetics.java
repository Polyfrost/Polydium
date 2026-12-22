package org.polyfrost.polydium.mixin.client.perf.essential;

import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.client.perf.EssentialRootGeometry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LevelRenderer.class, priority = 1500)
public abstract class MixinEssentialFirstPersonCosmetics {
    @TargetHandler(mixin = "gg.essential.mixins.transformers.client.renderer.entity.Mixin_RenderExtraClientCosmeticGeometryInFirstPerson", name = "renderExtraClientCosmeticGeometry")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$skipEmptyRootPass(CallbackInfo ci) {
        // In third person, Essential already leaves on its own once the player was drawn
        if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
        //? if >= 26.2 {
        Entity viewEntity = Minecraft.getInstance().gameRenderer.mainCamera().entity();
        //?} else if >= 1.21.11 {
        /*Entity viewEntity = Minecraft.getInstance().gameRenderer.getMainCamera().entity();
        *///?} else {
        /*Entity viewEntity = Minecraft.getInstance().gameRenderer.getMainCamera().getEntity();
        *///?}
        if (viewEntity instanceof AbstractClientPlayer player && EssentialRootGeometry.isEmpty(player)) {
            ci.cancel();
        }
    }
}
