/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 1.21.11,
 * src/main/java/me/cortex/nvidium/mixin/sodium/MixinRenderRegionManager.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.sodium;

//? if >= 26.1 && < 26.2 {
/*import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.BuilderTaskOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager;
import org.polyfrost.polydium.mesh.MeshWorldRenderer;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.sodiumCompat.INvidiumWorldRendererSetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(value = RenderRegionManager.class, remap = false)
public abstract class MixinSodium08RenderRegionManager implements INvidiumWorldRendererSetter {
    @Unique private MeshWorldRenderer renderer;

    @Inject(method = "uploadResults(Lnet/caffeinemc/mods/sodium/client/gl/device/CommandList;Ljava/util/Collection;)V",
            at = @At(value = "HEAD"), cancellable = true)
    private void redirectUpload(CommandList commandList, Collection<BuilderTaskOutput> results, CallbackInfo ci) {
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
*///?}
