package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 && < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.joml.Vector4f;
import org.polyfrost.polydium.client.perf.TransformWrites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.10 {
import org.joml.Vector3f;
//?}

@Mixin(targets = "net.minecraft.client.renderer.RenderType$CompositeRenderType", priority = 1100)
public abstract class MixinCompositeRenderTypeSharedDefaults {
    @WrapOperation(method = "draw", at = @At(value = "NEW", target = "(FFFF)Lorg/joml/Vector4f;"), require = 0)
    private Vector4f polydium$sharedWhite(float r, float g, float b, float a, Operation<Vector4f> original) {
        return r == 1.0F && g == 1.0F && b == 1.0F && a == 1.0F ? TransformWrites.WHITE : original.call(r, g, b, a);
    }

    //? if >= 1.21.10 {
    @WrapOperation(method = "draw", at = @At(value = "NEW", target = "()Lorg/joml/Vector3f;"), require = 0)
    private Vector3f polydium$sharedZero(Operation<Vector3f> original) {
        return TransformWrites.ZERO;
    }
    //?}
}
*///?}
