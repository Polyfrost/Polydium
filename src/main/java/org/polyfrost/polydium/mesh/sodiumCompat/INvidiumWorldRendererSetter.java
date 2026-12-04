/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/sodiumCompat/INvidiumWorldRendererSetter.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.sodiumCompat;

import org.polyfrost.polydium.mesh.MeshWorldRenderer;

public interface INvidiumWorldRendererSetter {
    void setWorldRenderer(MeshWorldRenderer renderer);
}
