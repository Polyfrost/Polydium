/*
 * Part of the Nvidium (https://github.com/MCRcortex/nvidium) port in Polydium:
 * the methods of src/main/java/me/cortex/nvidium/NvidiumWorldRenderer.java that the backend-neutral code calls.
 * Copyright (C) Cortex and the Nvidium contributors
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh;

import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.BuilderTaskOutput;
import org.polyfrost.polydium.mesh.managers.SectionManager;

import java.util.ArrayList;

public interface MeshWorldRenderer {
    void enqueueRegionSort(int regionId);

    void delete();

    void deleteSection(RenderSection section);

    void uploadBuildResult(BuilderTaskOutput buildOutput);

    void addDebugInfo(ArrayList<String> debugInfo);

    SectionManager getSectionManager();

    int getMaxGeometryMemory();
}
