package org.polyfrost.polydium.mixin.client.perf.direct;

//? if >= 1.21.5 {
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 1.21.8 {
import com.mojang.renderpearl.api.textures.GpuTextureView;
//?} else {
/*import com.mojang.renderpearl.api.textures.GpuTexture;
*///?}
//? if >= 1.21.11
import com.mojang.renderpearl.api.textures.GpuSampler;

//? if >= 26.3 {
@Mixin(targets = "com.mojang.renderpearl.frontend.FrontendRenderPass")
//?} else {
/*@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlRenderPass")
*///?}
public abstract class MixinDirectRenderingPassRead {
    //? if >= 26.3 {
    @Inject(method = "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;)V", at = @At("HEAD"))
    private void polydium$sampled(String name, GpuTextureView view, GpuSampler sampler, CallbackInfo ci) {
    //?} else if >= 1.21.11 {
    /*@Inject(method = "bindTexture", at = @At("HEAD"))
    private void polydium$sampled(String name, GpuTextureView view, GpuSampler sampler, CallbackInfo ci) {
    *///?} else if >= 1.21.8 {
    /*@Inject(method = "bindSampler", at = @At("HEAD"))
    private void polydium$sampled(String name, GpuTextureView view, CallbackInfo ci) {
    *///?} else {
    /*@Inject(method = "bindSampler", at = @At("HEAD"))
    private void polydium$sampled(String name, GpuTexture texture, CallbackInfo ci) {
    *///?}
        DirectRendering.mainRead(/*? if >= 1.21.8 {*/view != null ? view.texture() : null/*?} else {*//*texture*//*?}*/);
    }
}
//?}
