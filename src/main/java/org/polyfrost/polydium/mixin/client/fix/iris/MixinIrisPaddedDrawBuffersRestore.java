package org.polyfrost.polydium.mixin.client.fix.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.opengl.GlGraphicsShader$Pipeline", remap = false)
public abstract class MixinIrisPaddedDrawBuffersRestore {
    @Unique
    @WrapOperation(method = "restoreDrawBuffers(I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL20C;glDrawBuffers([I)V"))
    private void polydium$padDrawBuffers(int[] buffers, Operation<Void> original) {
        PaddedDrawBuffers.drawBuffers(buffers, original);
    }
}
//?}
