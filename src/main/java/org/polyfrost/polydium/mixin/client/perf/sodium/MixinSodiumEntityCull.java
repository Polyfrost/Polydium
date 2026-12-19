package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Sodium's entity cull check without its @WrapMethod, which boxes the arguments of every call. SodiumEntityCullSwap cancels Sodium's mixin when this applies.
@Mixin(EntityRenderer.class)
public abstract class MixinSodiumEntityCull<T extends Entity, S extends EntityRenderState> {
    @ModifyExpressionValue(method = "shouldRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;shouldRender(DDD)Z"))
    private boolean polydium$sodiumEntityCull(boolean inRange, @Local(argsOnly = true) T entity, @Local(argsOnly = true) float partialTicks) {
        if (!inRange) {
            return false;
        }
        SodiumWorldRenderer renderer = SodiumWorldRenderer.instanceNullable();
        return renderer == null || renderer.isEntityVisible((EntityRenderer<T, S>) (Object) this, entity, partialTicks);
    }
}
//?}
