package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.polyfrost.polydium.client.perf.ZipPackIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ReloadableResourceManager.class)
public abstract class MixinZipPackIndexRelease {
    @Inject(method = "createReload", at = @At("RETURN"))
    private void polydium$releaseIndexes(CallbackInfoReturnable<ReloadInstance> cir) {
        cir.getReturnValue().done().whenComplete((result, error) -> ZipPackIndex.clear());
    }
}
//?}
