package org.polyfrost.polydium.client.perf;

import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.data.SectionRenderDataUnsafe;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.client.PolydiumToggles;

public final class FarPlants {
    private static final long STRIDE = SectionRenderDataUnsafe.heapPointer(0L, 1);
    /** Render thread only, and read before the next section is looked up. */
    private static final long SCRATCH = SectionRenderDataUnsafe.allocateHeap(1);

    private FarPlants() {
    }

    public static boolean enabled() {
        return PolydiumToggles.hideFarPlants;
    }

    /** @return a copy of the section's draw data that starts after the plants at the front of its unassigned quads */
    public static long withoutPlants(long mesh, int plants) {
        long count = SectionRenderDataUnsafe.getVertexCount(mesh, 0);

        if (plants > count)
            return mesh;

        MemoryUtil.memCopy(mesh, SCRATCH, STRIDE);
        SectionRenderDataUnsafe.setBaseVertex(SCRATCH, SectionRenderDataUnsafe.getBaseVertex(mesh) + plants);
        SectionRenderDataUnsafe.setVertexCount(SCRATCH, 0, count - plants);

        if (plants == count)
            SectionRenderDataUnsafe.setSliceMask(SCRATCH, SectionRenderDataUnsafe.getSliceMask(mesh) & ~ModelQuadFacing.UNASSIGNED_MASK);

        return SCRATCH;
    }

    public interface Buffers {
        PlantQuads polydium$getPlantQuads();
    }

    public interface Storage {
        int polydium$getPlantVertices(int section);
    }

    public interface RenderList {
        boolean polydium$isFarForPlants(int section);
    }
}
