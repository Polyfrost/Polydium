/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/sodiumCompat/RepackagedSectionOutput.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.sodiumCompat;

import net.caffeinemc.mods.sodium.client.util.NativeBuffer;
import org.joml.Vector3i;

public record RepackagedSectionOutput(int quads,
                                      NativeBuffer geometry,
                                      int[] offsets,
                                      Vector3i min,
                                      Vector3i size,
                                      boolean overhang) {
    public void delete() {
        geometry.free();
    }
}
