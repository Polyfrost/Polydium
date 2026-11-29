package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.8 && < 26.2 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.GpuWaitMeter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^*
 * Slipstream skips the buffer swap, leaving Sodium's render-ahead fence as the place the CPU waits for the GPU.
 * Timing the whole handler also closes the meter's window on frames that don't wait.
 ^/
@Mixin(value = Minecraft.class, priority = 1500)
public abstract class MixinRenderAheadWaitMeter {
    @TargetHandler(mixin = "net.caffeinemc.mods.sodium.mixin.core.MinecraftMixin", name = "preRender")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), require = 0)
    private void polydium$beginFenceWait(CallbackInfo ci) {
        GpuWaitMeter.beginWait();
    }

    @TargetHandler(mixin = "net.caffeinemc.mods.sodium.mixin.core.MinecraftMixin", name = "preRender")
    @Inject(method = "@MixinSquared:Handler", at = @At("RETURN"), require = 0)
    private void polydium$endFenceWait(CallbackInfo ci) {
        if (!((Minecraft) (Object) this).options.enableVsync().get())
            GpuWaitMeter.endWait();
    }
}
*///?}
