package org.polyfrost.polydium.mixin.client.perf.etf;

//? if >= 1.21.11 {
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Collection;
import java.util.Map;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.EtfHandSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

// ETF walks the skins of every player it has seen to find the one on the hand
@Mixin(value = AvatarRenderer.class, priority = 1500)
public abstract class MixinEtfHandSkinLookup {
    @TargetHandler(mixin = "traben.entity_texture_features.mixin.mixins.entity.renderer.MixinPlayerEntityRenderer", name = "etf$renderHandFeatures")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Ltraben/entity_texture_features/utils/ETFLruCache;values()Ljava/util/Collection;", remap = false), require = 0, expect = 0)
    private Collection<?> polydium$lookUpOwnSkin(@Coerce Object skins, Operation<Collection<?>> original, @Local(argsOnly = true) Identifier skin) {
        Collection<?> own = EtfHandSkin.find((Map<?, ?>) skins, skin);
        return own != null ? own : original.call(skins);
    }
}
//?}
