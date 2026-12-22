package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.polyfrost.polydium.client.perf.BlockEntityCullBox;
import org.polyfrost.polydium.client.perf.BlockEntityCullBoxes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 1.21.10 {
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?}

// Entity Culling builds two AABBs per block entity per frame for its frustum test
@Mixin(value = BlockEntityRenderDispatcher.class, priority = 1500)
public abstract class MixinEntityCullingBlockEntityBox {
    @Inject(method = "onResourceManagerReload", at = @At("RETURN"))
    private void polydium$invalidateCullBoxes(CallbackInfo ci) {
        BlockEntityCullBoxes.RENDERER_EPOCH.incrementAndGet();
    }

    //? if >= 1.21.10 {
    @Unique
    private static final String POLYDIUM$MIXIN = "dev.tr7zw.entityculling.mixin.BlockEntityRenderDispatcherMixin";

    @Shadow
    public abstract <E extends BlockEntity, S extends BlockEntityRenderState> BlockEntityRenderer<E, S> getRenderer(E blockEntity);

    @Unique
    private @Nullable BlockEntity polydium$cullTarget;

    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "tryExtractRenderState")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Ldev/tr7zw/entityculling/EntityCullingModBase;setupAABB(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/AABB;"), require = 0, expect = 0)
    private AABB polydium$inline$cachedBox(@Coerce Object mod, BlockEntity blockEntity, BlockPos pos, Operation<AABB> original) {
        AABB cached = ((BlockEntityCullBox) blockEntity).polydium$cullBox(BlockEntityCullBoxes.RENDERER_EPOCH.get());
        this.polydium$cullTarget = cached == null ? blockEntity : null;
        return cached != null ? cached : original.call(mod, blockEntity, pos);
    }

    // Skips original for cached boxes: they were stored already inflated
    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "tryExtractRenderState")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;"), require = 0, expect = 0)
    private AABB polydium$inline$cachedInflate(AABB box, double amount, Operation<AABB> original) {
        return this.polydium$cullTarget == null ? box : original.call(box, amount);
    }

    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "tryExtractRenderState")
    @ModifyArg(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;isVisible(Lnet/minecraft/world/phys/AABB;)Z"), require = 0, expect = 0)
    private AABB polydium$cacheTestedBox(AABB box) {
        BlockEntity blockEntity = this.polydium$cullTarget;
        if (blockEntity != null) {
            this.polydium$cullTarget = null;
            BlockEntityCullBox holder = (BlockEntityCullBox) blockEntity;
            int epoch = BlockEntityCullBoxes.RENDERER_EPOCH.get();
            if (holder.polydium$cullBoxEpoch() != epoch) {
                boolean fixed = BlockEntityCullBoxes.fixedBounds(this.getRenderer(blockEntity).getClass());
                holder.polydium$setCullBox(fixed ? box : null, epoch);
            }
        }
        return box;
    }
    //?}
}
