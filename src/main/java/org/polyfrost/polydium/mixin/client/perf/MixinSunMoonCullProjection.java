package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.GameRenderer;
//? if >= 26.1 {
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
//?} else {
/*import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer;
*///?}
import org.joml.Matrix4f;
import org.polyfrost.polydium.client.perf.SunMoonCull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tells SunMoonCull the level's projection. The low priority puts this inside other mods' wraps, so it sees what they pass on. */
@Mixin(value = GameRenderer.class, priority = 500)
public abstract class MixinSunMoonCullProjection {
    //? if >= 26.1 {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"), require = 0)
    private GpuBufferSlice polydium$keepProjection(ProjectionMatrixBuffer buffer, Matrix4f projection, Operation<GpuBufferSlice> original) {
    //?} else {
    /*@WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PerspectiveProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"), require = 0)
    private GpuBufferSlice polydium$keepProjection(PerspectiveProjectionMatrixBuffer buffer, Matrix4f projection, Operation<GpuBufferSlice> original) {
    *///?}
        GpuBufferSlice slice = original.call(buffer, projection);
        SunMoonCull.projection(projection, slice);
        return slice;
    }
}
//?}
