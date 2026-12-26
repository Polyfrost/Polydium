package org.polyfrost.polydium.mixin.client.perf.cullfewerleaves;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = "dev.microcontrollers.cullfewerleaves.CullFewerLeaves", remap = false)
public abstract class MixinLeafCullScratchPos {
    @Unique
    private static final ThreadLocal<BlockPos.MutableBlockPos[]> polydium$scratch =
            ThreadLocal.withInitial(() -> new BlockPos.MutableBlockPos[]{new BlockPos.MutableBlockPos(), new BlockPos.MutableBlockPos()});

    @WrapOperation(method = "shouldCullSide", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Vec3i;multiply(I)Lnet/minecraft/core/Vec3i;", remap = true), remap = false, require = 0)
    private static Vec3i polydium$scaledNormal(Vec3i normal, int scale, Operation<Vec3i> original) {
        if (scale == 1) {
            return original.call(normal, scale);
        }
        return polydium$scratch.get()[0].set(normal.getX() * scale, normal.getY() * scale, normal.getZ() * scale);
    }

    // Skips original on purpose: offset is pure and its allocation is what the scratch position avoids
    @AllowInjector.OriginalCall(reason = "Reuses a scratch position; the call it replaces allocates one per neighbour")
    @WrapOperation(method = "shouldCullSide", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;", remap = true), remap = false, require = 0)
    private static BlockPos polydium$neighbor(BlockPos pos, Vec3i offset, Operation<BlockPos> original) {
        return polydium$scratch.get()[1].setWithOffset(pos, offset);
    }
}
