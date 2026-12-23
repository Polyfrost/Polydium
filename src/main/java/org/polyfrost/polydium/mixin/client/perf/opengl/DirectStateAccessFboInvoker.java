package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Package-private before 26.2. */
@Mixin(DirectStateAccess.class)
public interface DirectStateAccessFboInvoker {
    @Invoker("createFrameBufferObject")
    int polydium$createFrameBufferObject();
}
//?}
