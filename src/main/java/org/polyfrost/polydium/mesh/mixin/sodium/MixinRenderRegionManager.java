/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/mixin/sodium/MixinRenderRegionManager.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.sodium;

import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.MeshWorldRenderer;
import org.polyfrost.polydium.mesh.sodiumCompat.INvidiumWorldRendererSetter;
//? if < 26.2
/*import net.caffeinemc.mods.sodium.client.gl.device.CommandList;*/
//? if >= 26.1
import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.BuilderTaskOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(value = RenderRegionManager.class, remap = false)
public abstract class MixinRenderRegionManager implements INvidiumWorldRendererSetter {
    @Unique private MeshWorldRenderer renderer;

    //? if >= 26.2 {
    @Inject(method = "uploadResults(Ljava/util/Collection;Lnet/caffeinemc/mods/sodium/client/render/chunk/UniformBufferManager;)V",
            at = @At(value = "HEAD"), cancellable = true)
    private void redirectUpload(Collection<BuilderTaskOutput> results, UniformBufferManager uniforms, CallbackInfo ci) {
    //?} else if >= 26.1 {
    /*@Inject(method = "uploadResults(Lnet/caffeinemc/mods/sodium/client/gl/device/CommandList;Ljava/util/Collection;Lnet/caffeinemc/mods/sodium/client/render/chunk/UniformBufferManager;)V",
            at = @At(value = "HEAD"), cancellable = true)
    private void redirectUpload(CommandList commandList, Collection<BuilderTaskOutput> results, UniformBufferManager uniforms, CallbackInfo ci) {
    *///?} else {
    /*@Inject(method = "uploadResults(Lnet/caffeinemc/mods/sodium/client/gl/device/CommandList;Ljava/util/Collection;)V",
            at = @At(value = "HEAD"), cancellable = true)
    private void redirectUpload(CommandList commandList, Collection<BuilderTaskOutput> results, CallbackInfo ci) {
    *///?}
        if (Nvidium.IS_ENABLED) {
            for (BuilderTaskOutput result : results) {
                renderer.uploadBuildResult(result);
            }
            if (!Nvidium.VULKAN)
                ci.cancel();
        }
    }

    @Override
    public void setWorldRenderer(MeshWorldRenderer renderer) {
        this.renderer = renderer;
    }
}
