package org.polyfrost.polydium.mixin.client.perf.dh;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.client.perf.DhShutdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.render.QuadTree.LodQuadTree", remap = false)
public class MixinDhLodQuadTree {
    @WrapOperation(method = "/^lambda\\$tryRefreshRenderingBeaconsAsync\\$/", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V"), require = 0)
    private void polydium$wakeOnShutdown(long millis, Operation<Void> original) throws InterruptedException {
        DhShutdown.sleep(millis);
        original.call(0L);
    }
}
