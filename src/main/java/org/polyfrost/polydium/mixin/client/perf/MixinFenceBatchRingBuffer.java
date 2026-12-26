package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.polyfrost.polydium.client.perf.FenceBatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(MappableRingBuffer.class)
public abstract class MixinFenceBatchRingBuffer {
    // Skips original on purpose: FenceBatcher creates one shared fence for the whole frame later
    @AllowInjector.OriginalCall(reason = "Hands back a batched fence; creating vanilla's fence too would undo the batching")
    @WrapOperation(method = "rotate", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createFence()Lcom/mojang/renderpearl/api/commands/GpuFence;"))
    private GpuFence polydium$deferFence(CommandEncoder encoder, Operation<GpuFence> original) {
        return FenceBatcher.defer(this);
    }
}
*///?}
