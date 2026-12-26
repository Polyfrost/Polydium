package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.backend.opengl.GlFence;
import org.lwjgl.opengl.GL32;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GlFence.class)
public abstract class MixinGlFenceFlush {
    @ModifyArg(method = "awaitCompletion", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glClientWaitSync(JIJ)I"), index = 1)
    private int polydium$flushBeforeWait(long sync, int flags, long timeout) {
        // the fence may still be queued, and drivers like Intel's and Apple's never signal it before a flush
        return timeout == 0L ? flags : flags | GL32.GL_SYNC_FLUSH_COMMANDS_BIT;
    }
}
*///?}
