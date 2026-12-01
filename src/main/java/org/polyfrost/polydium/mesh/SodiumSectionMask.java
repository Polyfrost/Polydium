package org.polyfrost.polydium.mesh;

//? if >= 1.21.8
import org.polyfrost.polydium.client.perf.OcclusionCuller;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.LocalSectionIndex;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.caffeinemc.mods.sodium.client.util.iterator.ByteIterator;
import net.minecraft.core.SectionPos;
import org.polyfrost.polydium.mesh.managers.RegionManager;
import org.lwjgl.system.MemoryUtil;

import java.util.Arrays;
import java.util.Iterator;

public final class SodiumSectionMask {
    public static final int MASK_BYTES = 32;

    private static RenderSectionManager sodium;
    private static int[] order = new int[0];

    private SodiumSectionMask() {
    }

    public static void setSectionManager(RenderSectionManager manager) {
        sodium = manager;
    }

    public static void cull(ChunkRenderMatrices matrices, double x, double y, double z) {
        //? if >= 1.21.8 && < 26.3 {
        /*if (sodium != null)
            OcclusionCuller.cull(sodium.getRenderLists(), matrices, x, y, z);
        *///?}
    }

    public static int fill(RegionManager rm, long dst, short[] regionOrder, int regionCount) {
        MemoryUtil.memSet(dst, 0, (long) regionCount * MASK_BYTES);

        int count = 0;

        if (sodium != null) {
            if (order.length != rm.maxRegions()) {
                order = new int[rm.maxRegions()];
                Arrays.fill(order, -1);
            }

            for (int i = 0; i < regionCount; i++)
                order[regionOrder[i] & 0xFFFF] = i;

            Iterator<ChunkRenderList> lists = sodium.getRenderLists().iterator(false);

            while (lists.hasNext()) {
                ChunkRenderList list = lists.next();
                RenderRegion region = list.getRegion();
                int regionId = rm.regionIdOf(SectionPos.asLong(region.getX(), region.getY(), region.getZ()));

                if (regionId < 0 || order[regionId] < 0)
                    continue;

                ByteIterator sections = list.sectionsWithGeometryIterator(false);

                if (sections == null)
                    continue;

                //? if >= 1.21.8 {
                long[] hidden = OcclusionCuller.hiddenSections(region);
                //?} else
                /*long[] hidden = null;*/
                long mask = dst + (long) order[regionId] * MASK_BYTES;

                while (sections.hasNext()) {
                    int section = sections.nextByteAsInt();

                    if (hidden != null && (hidden[section >>> 6] >>> section & 1L) != 0L)
                        continue;

                    int slot = rm.sectionSlot(regionId, LocalSectionIndex.unpackY(section) << 6 | LocalSectionIndex.unpackZ(section) << 3 | LocalSectionIndex.unpackX(section));

                    if (slot < 0)
                        continue;

                    long word = mask + ((slot >>> 6) << 3);
                    MemoryUtil.memPutLong(word, MemoryUtil.memGetLong(word) | 1L << slot);
                    count++;
                }
            }

            for (int i = 0; i < regionCount; i++)
                order[regionOrder[i] & 0xFFFF] = -1;
        }

        Nvidium.lastDrawnSections = count;

        return count;
    }
}
