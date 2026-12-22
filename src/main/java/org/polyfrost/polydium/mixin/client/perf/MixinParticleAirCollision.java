package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.particle.Particle;
//? if < 26.2
/*import net.minecraft.world.entity.Entity;*/
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.polyfrost.polydium.client.perf.ParticleAirCollision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(Particle.class)
public abstract class MixinParticleAirCollision {
    @Unique
    private ParticleAirCollision.@Nullable Memo polydium$airMemo;

    @WrapOperation(
            method = "move(DDD)V",
            at = @At(
                    value = "INVOKE",
                    //? if >= 26.2 {
                    target = "Lnet/minecraft/world/entity/Entity;collideBoundingBox(Lnet/minecraft/world/phys/shapes/CollisionContext;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"
                    //?} else {
                    /*target = "Lnet/minecraft/world/entity/Entity;collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"
                    *///?}
            )
    )
    private Vec3 polydium$inline$skipAirCollision(/*? if >= 26.2 {*/CollisionContext/*?} else {*//*Entity*//*?}*/ context, Vec3 movement, AABB box, Level level, List<VoxelShape> colliders, Operation<Vec3> original) {
        ParticleAirCollision.Memo memo = this.polydium$airMemo;
        if (memo == null)
            this.polydium$airMemo = memo = new ParticleAirCollision.Memo();
        Vec3 resolved;
        if (colliders.isEmpty()
                //? if >= 26.2 {
                && (resolved = ParticleAirCollision.collide(level, context, box, movement, memo)) != null
                //?} else {
                /*&& context == null && (resolved = ParticleAirCollision.collide(level, CollisionContext.empty(), box, movement, memo)) != null
                *///?}
        ) {
            return resolved;
        }
        return original.call(context, movement, box, level, colliders);
    }
}
//?}
