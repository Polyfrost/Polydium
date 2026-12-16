package org.polyfrost.polydium.mixin.client.perf;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.polyfrost.polydium.client.perf.BlockEntityCullBox;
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
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;
//?}

// Entity Culling builds two AABBs per block entity per frame for its frustum test
@Mixin(value = BlockEntityRenderDispatcher.class, priority = 1500)
public abstract class MixinEntityCullingBlockEntityBox {
    @Inject(method = "onResourceManagerReload", at = @At("RETURN"))
    private void polydium$invalidateCullBoxes(CallbackInfo ci) {
        BlockEntityCullBox.RENDERER_EPOCH.incrementAndGet();
    }

    //? if >= 1.21.10 {
    private static final String POLYDIUM$MIXIN = "dev.tr7zw.entityculling.mixin.BlockEntityRenderDispatcherMixin";

    @Shadow
    public abstract <E extends BlockEntity, S extends BlockEntityRenderState> BlockEntityRenderer<E, S> getRenderer(E blockEntity);

    @Unique
    private BlockEntity polydium$cullTarget;

    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "tryExtractRenderState")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Ldev/tr7zw/entityculling/EntityCullingModBase;setupAABB(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/AABB;"), require = 0, expect = 0)
    private AABB polydium$inline$cachedBox(@Coerce Object mod, BlockEntity blockEntity, BlockPos pos, Operation<AABB> original) {
        AABB cached = ((BlockEntityCullBox) blockEntity).polydium$cullBox(BlockEntityCullBox.RENDERER_EPOCH.get());
        this.polydium$cullTarget = cached == null ? blockEntity : null;
        return cached != null ? cached : original.call(mod, blockEntity, pos);
    }

    @SuppressWarnings("checkstyle:NoRedirect") // TODO: needed?
    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "tryExtractRenderState")
    @Redirect(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;"), require = 0, expect = 0)
    private AABB polydium$cachedInflate(AABB box, double amount) {
        return this.polydium$cullTarget == null ? box : box.inflate(amount);
    }

    @SuppressWarnings("checkstyle:NoRedirect") // TODO: needed?
    @TargetHandler(mixin = POLYDIUM$MIXIN, name = "tryExtractRenderState")
    @Redirect(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;isVisible(Lnet/minecraft/world/phys/AABB;)Z"), require = 0, expect = 0)
    private boolean polydium$cacheTestedBox(Frustum frustum, AABB box) {
        BlockEntity blockEntity = this.polydium$cullTarget;
        if (blockEntity != null) {
            this.polydium$cullTarget = null;
            BlockEntityCullBox holder = (BlockEntityCullBox) blockEntity;
            int epoch = BlockEntityCullBox.RENDERER_EPOCH.get();
            if (holder.polydium$cullBoxEpoch() != epoch) {
                boolean fixed = BlockEntityCullBox.fixedBounds(this.getRenderer(blockEntity).getClass());
                holder.polydium$setCullBox(fixed ? box : null, epoch);
            }
        }
        return frustum.isVisible(box);
    }
    //?}
}
