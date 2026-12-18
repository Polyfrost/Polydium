/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/renderers/Phase.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.gl.renderers;

import org.polyfrost.polydium.mesh.gl.util.GPUTiming;

public abstract class Phase {
    GPUTiming timing = new GPUTiming();

    public void delete() {
        timing.free();
    }

    public GPUTiming getTiming() {
        return timing;
    }
}
