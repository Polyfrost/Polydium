/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/mixin/sodium/MixinChunkBuildOutput.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.sodium;

import org.polyfrost.polydium.mesh.sodiumCompat.IRepackagedResult;
import org.polyfrost.polydium.mesh.sodiumCompat.RepackagedSectionOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkBuildOutput.class, remap = false)
public class MixinChunkBuildOutput implements IRepackagedResult {
    @Unique private RepackagedSectionOutput repackagedSectionOutput;

    public RepackagedSectionOutput getOutput() {
        return repackagedSectionOutput;
    }

    public void set(RepackagedSectionOutput output) {
        repackagedSectionOutput = output;
    }

    @Inject(method = "destroy", at = @At("HEAD"))
    private void cleanup(CallbackInfo ci) {
        if (repackagedSectionOutput != null) {
            repackagedSectionOutput.delete();
        }
    }
}
