package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinNameVisibilityTeam {
    // The local player's team is only read when the entity has a team.
    @WrapOperation(method = /*? if >= 1.21.2 {*/"shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z"/*?} else {*//*"shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z"*//*?}*/, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getTeam()Lnet/minecraft/world/scores/PlayerTeam;"))
    private PlayerTeam polydium$skipOwnTeam(LocalPlayer player, Operation<PlayerTeam> original, @Local Team team) {
        return team != null ? original.call(player) : null;
    }
}
