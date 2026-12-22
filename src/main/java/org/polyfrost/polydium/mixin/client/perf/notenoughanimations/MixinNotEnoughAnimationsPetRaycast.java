package org.polyfrost.polydium.mixin.client.perf.notenoughanimations;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.polyfrost.polydium.client.perf.NotEnoughAnimationsPetHit;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

// Not Enough Animations searches for a pet in front of every crouching player each frame
@Pseudo
@Mixin(targets = "dev.tr7zw.notenoughanimations.animations.hands.PetAnimation", remap = false)
public abstract class MixinNotEnoughAnimationsPetRaycast {
    @WrapOperation(method = "isValid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;", remap = true), remap = false, require = 0, expect = 0)
    private EntityHitResult polydium$raycastOncePerTick(Entity player, Vec3 from, Vec3 to, AABB box, Predicate<Entity> filter, double range, Operation<EntityHitResult> original) {
        long tick = PerfClock.tick;
        NotEnoughAnimationsPetHit last = NotEnoughAnimationsPetHit.BY_PLAYER.get(player);
        if (last != null && last.answers(tick, from, to, box)) {
            if (last.hit() == null) return null;
            EntityHitResult hit = last.hit().get();
            if (hit != null) return hit;
        }
        EntityHitResult hit = original.call(player, from, to, box, filter, range);
        NotEnoughAnimationsPetHit.BY_PLAYER.put(player, NotEnoughAnimationsPetHit.of(tick, from, to, box, hit));
        return hit;
    }
}
