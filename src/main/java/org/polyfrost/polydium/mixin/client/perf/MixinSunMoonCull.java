package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3
import com.llamalad7.mixinextras.sugar.Local;
//? if < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.LevelRenderer;
*///?} else {
import net.minecraft.client.renderer.SkyRenderer;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
//?}
//? if >= 1.21.11 && < 26.3 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4fStack;
*///?}
//? if >= 26.3
import org.joml.Matrix4f;
import org.polyfrost.polydium.client.perf.SunMoonCull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Leaves out the sun or the moon while its quad is off screen (see SunMoonCull). It stops where the matrix is done and
 * nothing is uploaded yet, after every other mod's say in whether, where and how large the body is drawn.
 */
//? if >= 1.21.11 {
@Mixin(SkyRenderer.class)
//?} else
/*@Mixin(LevelRenderer.class)*/
public abstract class MixinSunMoonCull {
    //? if >= 26.3 {
    @Inject(method = {"renderSun", "renderMoon"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getDynamicUniforms()Lnet/minecraft/client/renderer/DynamicGpuData;"), cancellable = true, require = 0)
    private void polydium$skipOffScreen(CallbackInfo ci, @Local Matrix4f modelView) {
        if (SunMoonCull.skip(modelView)) {
            // MixinSkyFarPlane clears this when renderSun returns, which it now does early
            SkyFarPlane.drawingSun(false);
            ci.cancel();
        }
    }
    //?} else if >= 1.21.11 {
    /*@Inject(method = {"renderSun", "renderMoon"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getDynamicUniforms()Lnet/minecraft/client/renderer/DynamicUniforms;"), cancellable = true, require = 0)
    private void polydium$skipOffScreen(CallbackInfo ci) {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        if (SunMoonCull.skip(modelView)) {
            modelView.popMatrix();
            // MixinSkyFarPlane clears this when renderSun returns, which it now does early
            SkyFarPlane.drawingSun(false);
            ci.cancel();
        }
    }
    *///?} else {
    /*// The first of the three quads drawn this way is the sunrise
    @WrapOperation(
            method = "renderSky",
            at = {
                @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V", ordinal = 1),
                @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V", ordinal = 2)
            },
            require = 0
    )
    private void polydium$skipOffScreen(MeshData mesh, Operation<Void> original) {
        if (SunMoonCull.skip(mesh)) {
            mesh.close();
        } else {
            original.call(mesh);
        }
    }
    *///?}

    // The sky renderer is made anew after every resource reload
    @Inject(method = /*? if >= 1.21.11 {*/"<init>"/*?} else {*//*"onResourceManagerReload"*//*?}*/, at = @At("RETURN"))
    private void polydium$resourcesReloaded(CallbackInfo ci) {
        SunMoonCull.resourcesReloaded();
    }
}
