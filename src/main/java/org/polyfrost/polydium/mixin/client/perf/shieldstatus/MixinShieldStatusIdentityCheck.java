package org.polyfrost.polydium.mixin.client.perf.shieldstatus;

//? if >= 1.21.8 {
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.polyfrost.polydium.client.perf.ShieldStatusGuiKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = GuiRenderer.class, priority = 1500)
public class MixinShieldStatusIdentityCheck {
    @Unique
    private static final String POLYDIUM$MIXIN = "walksy.shieldstatus.mixin.GuiRendererMixin";

    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "prepareItemElements")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Ljava/lang/Object;toString()Ljava/lang/String;"), require = 0, expect = 0)
    private String polydium$cachedShieldCheck(Object identity, Operation<String> original) {
        return ShieldStatusGuiKey.identityText(identity, original::call);
    }

    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "prepareItemElements")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/TrackingItemStackRenderState;setAnimated()V"), require = 0, expect = 0)
    private void polydium$keyedShield(TrackingItemStackRenderState item, Operation<Void> original) {
        if (!ShieldStatusGuiKey.keyed(item.getModelIdentity())) original.call(item);
    }
}
//?}
