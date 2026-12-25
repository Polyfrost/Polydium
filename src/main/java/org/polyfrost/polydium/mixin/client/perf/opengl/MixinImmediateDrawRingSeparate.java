package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.lwjgl.opengl.ARBVertexAttribBinding;
import org.polyfrost.polydium.client.perf.ImmediateDrawRing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.blaze3d.opengl.VertexArrayCache$Separate")
public abstract class MixinImmediateDrawRingSeparate {
    @Inject(method = "bindVertexArray", at = @At("RETURN"))
    private void polydium$bindRingOffset(VertexFormat format, GlBuffer buffer, CallbackInfo ci) {
        if (ImmediateDrawRing.holds(buffer)) {
            ARBVertexAttribBinding.glBindVertexBuffer(0, buffer.handle, ImmediateDrawRing.vertexOffset(), format.getVertexSize());
        }
    }
}
*///?}
