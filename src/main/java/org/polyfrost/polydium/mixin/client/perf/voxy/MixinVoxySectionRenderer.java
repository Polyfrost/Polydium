package org.polyfrost.polydium.mixin.client.perf.voxy;

//? if >= 26.2 {
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL46C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Mesa reads the draw count from GL_PARAMETER_BUFFER even for plain glMultiDrawElementsIndirect, so a leftover binding drops terrain draws
@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.rendering.section.backend.mdic.MDICSectionRenderer", remap = false)
public class MixinVoxySectionRenderer {
    @Inject(method = {
            "renderTerrain(Lme/cortex/voxy/client/core/rendering/section/backend/mdic/MDICViewport;JJI)V",
            "renderTranslucent(Lme/cortex/voxy/client/core/rendering/section/backend/mdic/MDICViewport;)V"
    }, at = @At("TAIL"), require = 0)
    private void polydium$unbindParameterBuffer(CallbackInfo ci) {
        GL15C.glBindBuffer(GL46C.GL_PARAMETER_BUFFER, 0);
    }
}
//?}
