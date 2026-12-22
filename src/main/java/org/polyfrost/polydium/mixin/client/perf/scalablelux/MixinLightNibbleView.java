package org.polyfrost.polydium.mixin.client.perf.scalablelux;

import net.minecraft.world.level.chunk.DataLayer;
import org.polyfrost.polydium.client.perf.LightNibbleView;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "ca.spottedleaf.starlight.common.light.SWMRNibbleArray", remap = false)
public abstract class MixinLightNibbleView {
    @Shadow
    protected volatile int stateVisible;
    @Shadow
    protected volatile byte[] storageVisible;
    @Shadow
    protected byte[] storageUpdating;

    @Unique
    private boolean polydium$shared;

    @Shadow
    public abstract boolean isDirty();

    @AllowInjector.CancellableInject(reason = "Returns a view of the same light data; other mods' hooks at HEAD must still run")
    @Inject(method = "toVanillaNibble", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$view(CallbackInfoReturnable<DataLayer> cir) {
        if (LightNibbleView.viewer == Thread.currentThread()) {
            synchronized (this) {
                if (this.stateVisible == 2) {
                    this.polydium$shared = true;
                    cir.setReturnValue(new DataLayer(this.storageVisible));
                }
            }
        }
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Inject(method = "updateVisible", at = @At("HEAD"), require = 0)
    private void polydium$unshare(CallbackInfoReturnable<Boolean> cir) {
        if (!this.isDirty())
            return;
        synchronized (this) {
            if (this.polydium$shared) {
                this.polydium$shared = false;
                byte[] visible = this.storageVisible;
                if (visible != null) {
                    byte[] copy = visible.clone();
                    // A state-only change leaves both aliased, and updateVisible would pool the shared array
                    if (this.storageUpdating == visible)
                        this.storageUpdating = copy;
                    this.storageVisible = copy;
                }
            }
        }
    }
}
