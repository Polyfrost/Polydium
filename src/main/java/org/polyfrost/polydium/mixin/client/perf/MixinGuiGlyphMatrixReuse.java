package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
//?} else {
/*import net.minecraft.client.gui.render.state.GlyphRenderState;
*///?}
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(GlyphRenderState.class)
public class MixinGuiGlyphMatrixReuse {
    @Unique
    private static final Matrix4f polydium$SCRATCH = new Matrix4f();

    @AllowInjector.OriginalCall(reason = "Returns a reused identity matrix; the call it replaces allocates one each time")
    @WrapOperation(method = "buildVertices", at = @At(value = "NEW", target = "()Lorg/joml/Matrix4f;"))
    private Matrix4f polydium$reuseMatrix(Operation<Matrix4f> original) {
        return polydium$SCRATCH.identity();
    }
}
//?}
