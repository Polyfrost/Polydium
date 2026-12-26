package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.polyfrost.polydium.client.perf.BlockEntityCenter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderer.class)
public interface MixinBlockEntityRenderDistance {
    // Vanilla allocates a Vec3 per block entity per frame for the distance check
    @WrapOperation(method = "shouldRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 polydium$inline$cachedCenter(Vec3i pos, Operation<Vec3> original, BlockEntity blockEntity) {
        BlockEntityCenter holder = (BlockEntityCenter) blockEntity;
        Vec3 center = holder.polydium$center();
        if (center == null || center.x != pos.getX() + 0.5 || center.y != pos.getY() + 0.5 || center.z != pos.getZ() + 0.5)
            center = original.call(pos);
        holder.polydium$setCenter(center);
        return center;
    }
}
