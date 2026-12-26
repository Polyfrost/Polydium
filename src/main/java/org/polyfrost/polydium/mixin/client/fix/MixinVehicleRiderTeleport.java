package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
public abstract class MixinVehicleRiderTeleport {
    //? if >= 1.21.4 {
    @WrapOperation(method = {"handleEntityPositionSync", "handleTeleportEntity"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hasIndirectPassenger(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean polydium$snapRiderToVehicle(Entity entity, Entity passenger, Operation<Boolean> original) {
        Entity vehicle = entity.getVehicle();
        if (vehicle != null)
            vehicle.positionRider(entity);
        return original.call(entity, passenger);
    }
    //?} else {
    /*@WrapOperation(method = "handleTeleportEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isControlledByLocalInstance()Z"))
    private boolean polydium$snapRiderToVehicle(Entity entity, Operation<Boolean> original) {
        Entity vehicle = entity.getVehicle();
        if (vehicle == null)
            return original.call(entity);
        vehicle.positionRider(entity);
        return true;
    }
    *///?}
}
