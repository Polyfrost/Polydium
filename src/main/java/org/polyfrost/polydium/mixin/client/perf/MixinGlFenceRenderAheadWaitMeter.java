package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.opengl.GlFence;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.GpuWaitMeter;
import org.spongepowered.asm.mixin.Mixin;

/^*
 * Without the buffer swap, a GPU-bound CPU can also wait in the fences of the game's ring buffers.
 ^/
@Mixin(GlFence.class)
public abstract class MixinGlFenceRenderAheadWaitMeter {
    @WrapMethod(method = "awaitCompletion")
    private boolean polydium$timeFenceWait(long timeout, Operation<Boolean> original) {
        if (timeout == 0L || Minecraft.getInstance().options.enableVsync().get())
            return original.call(timeout);

        GpuWaitMeter.beginWait();
        boolean done = original.call(timeout);
        GpuWaitMeter.endWait();

        return done;
    }
}
*///?}
