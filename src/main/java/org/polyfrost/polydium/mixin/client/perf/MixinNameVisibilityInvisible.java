package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class MixinNameVisibilityInvisible {
    @Shadow
    public abstract boolean isInvisible();

    // A visible entity is never invisible to anyone, whatever its team, so the scoreboard lookups cannot change the result.
    @WrapOperation(method = "isInvisibleTo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeam()Lnet/minecraft/world/scores/PlayerTeam;"))
    private PlayerTeam polydium$skipVisibleTeam(Entity instance, Operation<PlayerTeam> original) {
        return this.isInvisible() ? original.call(instance) : null;
    }
}
