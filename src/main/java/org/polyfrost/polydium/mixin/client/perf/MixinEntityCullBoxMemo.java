package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.At;
//?}
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.polyfrost.polydium.client.perf.CullBoxMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(Entity.class)
public abstract class MixinEntityCullBoxMemo implements CullBoxMemo {
    @Unique
    private @Nullable AABB polydium$memoBase;
    @Unique
    private long polydium$memoDx;
    @Unique
    private long polydium$memoDy;
    @Unique
    private long polydium$memoDz;
    @Unique
    private @Nullable AABB polydium$memoBox;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Override
    public AABB polydium$moveCullBox(AABB base, double dx, double dy, double dz) {
        if (!RenderSystem.isOnRenderThread()) {
            return base.move(dx, dy, dz);
        }
        long bx = Double.doubleToRawLongBits(dx);
        long by = Double.doubleToRawLongBits(dy);
        long bz = Double.doubleToRawLongBits(dz);
        AABB box = this.polydium$memoBox;
        if (box == null || base != this.polydium$memoBase || bx != this.polydium$memoDx || by != this.polydium$memoDy || bz != this.polydium$memoDz) {
            box = base.move(dx, dy, dz);
            this.polydium$memoBox = box;
            this.polydium$memoBase = base;
            this.polydium$memoDx = bx;
            this.polydium$memoDy = by;
            this.polydium$memoDz = bz;
        }
        return box;
    }

    //? if >= 26.3 {
    // AABB.move is pure, so the memo computes misses itself rather than through original
    @AllowInjector.OriginalCall(reason = "Returns the memoized culling box; the call it replaces allocates one each time")
    @WrapOperation(method = "getInterpolatedBoundingBox", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;move(DDD)Lnet/minecraft/world/phys/AABB;"))
    private AABB polydium$memoInterpolatedBox(AABB base, double dx, double dy, double dz, Operation<AABB> original) {
        return this.polydium$moveCullBox(base, dx, dy, dz);
    }
    //?}
}
