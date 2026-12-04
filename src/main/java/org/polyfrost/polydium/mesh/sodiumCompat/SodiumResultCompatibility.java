/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/sodiumCompat/SodiumResultCompatibility.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.sodiumCompat;

import it.unimi.dsi.fastutil.longs.LongArrays;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.config.TranslucencySortingLevel;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.BuilderTaskOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkSortOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.data.BuiltSectionMeshParts;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.impl.CompactChunkVertex;
import net.caffeinemc.mods.sodium.client.util.NativeBuffer;
import net.minecraft.client.Minecraft;
import org.joml.Vector3i;
import org.lwjgl.system.MemoryUtil;
//? if >= 26.1 && < 26.2 {
/*import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
*///?}

public class SodiumResultCompatibility {
    public static final int VULKAN_VERTEX_STRIDE = 16;
    //? if >= 26.1 && < 26.2 {
    /*
    private static final boolean SODIUM_08 = PolydiumMixinPlugin.SODIUM_V08;
    private static final MethodHandle RENDER_08;
    private static final MethodHandle REUSING_INDEX_DATA_08;

    static {
        MethodHandle render = null, reusing = null;
        if (SODIUM_08) {
            try {
                render = MethodHandles.publicLookup().findGetter(BuilderTaskOutput.class, "render", RenderSection.class);
                reusing = MethodHandles.publicLookup().findVirtual(ChunkSortOutput.class, "isReusingUploadedIndexData", MethodType.methodType(boolean.class));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Sodium 0.8.x without BuilderTaskOutput.render / ChunkSortOutput.isReusingUploadedIndexData", e);
            }
        }
        RENDER_08 = render;
        REUSING_INDEX_DATA_08 = reusing;
    }
    *///?}

    public static RenderSection section(BuilderTaskOutput output) {
        //? if >= 26.2 {
        return output.section;
        //?} else if >= 26.1 {
        /*if (!SODIUM_08)
            return output.section;
        try {
            return (RenderSection) RENDER_08.invokeExact(output);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
        *///?} else
        /*return output.render;*/
    }

    public static boolean containsNewIndexData(ChunkSortOutput output) {
        //? if >= 26.2 {
        return output.containsNewIndexData();
        //?} else if >= 26.1 {
        /*if (!SODIUM_08)
            return output.containsNewIndexData();
        try {
            return !(boolean) REUSING_INDEX_DATA_08.invokeExact(output);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
        *///?} else
        /*return !output.isReusingUploadedIndexData();*/
    }

    public static RepackagedSectionOutput repackage(ChunkBuildOutput result, int formatSize) {
        boolean translucent = !Nvidium.VULKAN;
        int geometryBytes = result.meshes.entrySet().stream()
                .filter(entry -> translucent || entry.getKey() != DefaultTerrainRenderPasses.TRANSLUCENT)
                .mapToInt(entry -> entry.getValue().getVertexData().getLength()).sum();
        int outStride = Nvidium.VULKAN ? VULKAN_VERTEX_STRIDE : formatSize;
        var output = new NativeBuffer(geometryBytes / formatSize * outStride);
        var offsets = new int[8];
        var min = new Vector3i(2000);
        var max = new Vector3i(-2000);
        packageSectionGeometry(formatSize, outStride, output, offsets, result, min, max, translucent);

        boolean overhang = min.x < 0 || min.y < 0 || min.z < 0 || max.x > 16 || max.y > 16 || max.z > 16;
        Vector3i size;
        {
            min.x = Math.max(min.x, 0);
            min.y = Math.max(min.y, 0);
            min.z = Math.max(min.z, 0);
            min.x = Math.min(min.x, 15);
            min.y = Math.min(min.y, 15);
            min.z = Math.min(min.z, 15);

            max.x = Math.min(max.x, 16);
            max.y = Math.min(max.y, 16);
            max.z = Math.min(max.z, 16);
            max.x = Math.max(max.x, 0);
            max.y = Math.max(max.y, 0);
            max.z = Math.max(max.z, 0);

            size = new Vector3i(max.x - min.x - 1, max.y - min.y - 1, max.z - min.z - 1);

            size.x = Math.min(15, Math.max(size.x, 0));
            size.y = Math.min(15, Math.max(size.y, 0));
            size.z = Math.min(15, Math.max(size.z, 0));
        }
        var repackagedGeometry = new RepackagedSectionOutput((geometryBytes/formatSize)/4, output, offsets, min, size, overhang);
        return repackagedGeometry;
    }

    private static void copyQuad(long from, long too) {
        long quadSize = Nvidium.sodiumVertexFormat() ?
                CompactChunkVertex.STRIDE * 4 :
                NvidiumCompactChunkVertex.STRIDE * 4;
        MemoryUtil.memCopy(from, too, quadSize);
    }

    public static int[] vertexSegments(BuiltSectionMeshParts parts) {
        //? if >= 1.21.8 || < 1.21.4 {
        return parts.getVertexSegments();
        //?} else {
        /*int[] counts = parts.getVertexCounts();
        int[] segments = new int[ModelQuadFacing.COUNT * 2];
        for (int i = 0; i < ModelQuadFacing.COUNT; i++) {
            segments[i * 2] = counts[i];
            segments[i * 2 + 1] = i;
        }
        return segments;
        *///?}
    }

    private static int[] computeRanges(int[] segments) {
        var ranges = new int[14];

        int offset = 0;
        for (int i = 0; i < ModelQuadFacing.COUNT; i++) {
            var count = segments[i * 2];
            var facing = segments[i * 2 + 1];
            if (count > 0) {
                ranges[facing * 2 + 1] = count;
                ranges[facing * 2] = offset;
            }
            offset += count;
        }

        return ranges;
    }

    private static int copyRange(BuiltSectionMeshParts meshData, int offset, int count, long dst, int formatSize, int outStride, Vector3i min, Vector3i max) {
        long src = MemoryUtil.memAddress(meshData.getVertexData().getDirectBuffer()) + (long) offset * formatSize;
        if (outStride == formatSize)
            MemoryUtil.memCopy(src, dst, (long) count * formatSize);

        for (int j = 0; j < count; j++) {
            long base = src + (long) j * formatSize;
            updateSectionBounds(min, max, base);
            if (outStride != formatSize)
                packVulkanVertex(base, dst + (long) j * outStride);
        }

        return count / 4;
    }

    private static void packVulkanVertex(long src, long dst) {
        int hi = MemoryUtil.memGetInt(src);
        int lo = MemoryUtil.memGetInt(src + 4);
        int colour = MemoryUtil.memGetInt(src + 8);
        int light = MemoryUtil.memGetInt(src + 16);
        int cutoff = (light >>> 17) & 3;
        MemoryUtil.memPutInt(dst, position16(hi, lo, 0) | position16(hi, lo, 10) << 16);
        MemoryUtil.memPutInt(dst + 4, position16(hi, lo, 20) | (light & 0xFFFF) << 16);
        MemoryUtil.memPutInt(dst + 8, MemoryUtil.memGetInt(src + 12));
        MemoryUtil.memPutInt(dst + 12, (colour & ~(3 << 24)) | cutoff << 24);
    }

    private static int position16(int hi, int lo, int shift) {
        int position = (((hi >>> shift) & 0x3FF) << 10) | ((lo >>> shift) & 0x3FF);
        return Math.min((position + 8) >> 4, 0xFFFF);
    }

    private static void packageSectionGeometry(int formatSize, int outStride, NativeBuffer output, int[] outOffsets, ChunkBuildOutput result, Vector3i min, Vector3i max, boolean translucent) {
        int offset = 0;
        long outPtr = MemoryUtil.memAddress(output.getDirectBuffer());

        var translucentData = translucent ? result.meshes.get(DefaultTerrainRenderPasses.TRANSLUCENT) : null;

        if (translucentData != null && Nvidium.config.translucency_sorting_level == TranslucencySortingLevel.SODIUM) {
            var translucentRanges = computeRanges(vertexSegments(translucentData));
            for (int i = 0; i < ModelQuadFacing.COUNT; i++) {
                offset += copyRange(
                        translucentData,
                        translucentRanges[i * 2],
                        translucentRanges[i * 2 + 1],
                        outPtr + offset * 4L * outStride,
                        formatSize,
                        outStride,
                        min,
                        max
                );
            }
        } else if (translucentData != null) {
            //? if >= 26.2 {
            var cameraPos = Minecraft.getInstance().gameRenderer.mainCamera().position();
            //?} else if >= 1.21.8 {
            /*var cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().position();
            *///?} else
            /*var cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();*/

            var section = section(result);
            float cpx = (float) (cameraPos.x - (section.getChunkX()<<4));
            float cpy = (float) (cameraPos.y - (section.getChunkY()<<4));
            float cpz = (float) (cameraPos.z - (section.getChunkZ()<<4));

            {
                float len = (float) Math.sqrt(cpx*cpx + cpy*cpy + cpz*cpz);
                cpx *= 1/len;
                cpy *= 1/len;
                cpz *= 1/len;

                len = Math.min(len, 32);

                cpx *= len;
                cpy *= len;
                cpz *= len;
            }

            int quadCount = translucentData.getVertexData().getLength() / (formatSize * 4);

            int quadId = 0;
            long[] srcs = new long[7];
            long[] sortingData = new long[quadCount];
            var ranges = computeRanges(vertexSegments(translucentData));

            for (int i = 0; i < ModelQuadFacing.COUNT; i++) {
                var off = ranges[i * 2];
                var count = ranges[i * 2 + 1];

                long src = MemoryUtil.memAddress(translucentData.getVertexData().getDirectBuffer()) + (long) off * formatSize;
                srcs[i] = src;

                float cx = 0;
                float cy = 0;
                float cz = 0;
                for (int j = 0; j < count; j++) {
                    long base = src + (long) j * formatSize;

                    float x, y, z;
                    if (Nvidium.sodiumVertexFormat()) {
                        int hi = MemoryUtil.memGetInt(base);
                        int lo = MemoryUtil.memGetInt(base + 4);

                        x = scalePos((((hi >> 0) & 0x3FF) << 10) | ((lo >> 0) & 0x3FF));
                        y = scalePos((((hi >> 10) & 0x3FF) << 10) | ((lo >> 10) & 0x3FF));
                        z = scalePos((((hi >> 20) & 0x3FF) << 10) | ((lo >> 20) & 0x3FF));

                    } else {
                        x = decodePosition(MemoryUtil.memGetShort(base));
                        y = decodePosition(MemoryUtil.memGetShort(base + 2));
                        z = decodePosition(MemoryUtil.memGetShort(base + 4));
                    }
                    updateSectionBounds(min, max, base);

                    cx += x;
                    cy += y;
                    cz += z;

                    if ((j&3) == 3) {
                        cx *= 1 / 4f;
                        cy *= 1 / 4f;
                        cz *= 1 / 4f;

                        float dx = cx-cpx;
                        float dy = cy-cpy;
                        float dz = cz-cpz;

                        float dist = dx*dx + dy*dy + dz*dz;

                        int sortDistance = (int) (dist*(1<<12));

                        long packedSortingData = (((long)sortDistance)<<32)|((((long) j>>2)<<3)|i);
                        sortingData[quadId++] = packedSortingData;

                        cx = 0;
                        cy = 0;
                        cz = 0;
                    }
                }
            }

            if (quadId != sortingData.length) {
                throw new IllegalStateException();
            }

            LongArrays.radixSort(sortingData);

            for (int i = 0; i < sortingData.length; i++) {
                long data = sortingData[i];
                copyQuad(srcs[(int) (data&7)] + ((data>>3)&((1L<<29)-1))*4*formatSize, outPtr + ((sortingData.length-1)-i) * 4L * formatSize);
            }
            offset += quadCount;
        }

        outOffsets[7] = offset;

        var solid = result.meshes.get(DefaultTerrainRenderPasses.SOLID);
        var cutout = result.meshes.get(DefaultTerrainRenderPasses.CUTOUT);

        var solidRanges = solid != null ? computeRanges(vertexSegments(solid)) : null;
        var cutoutRanges = cutout != null ? computeRanges(vertexSegments(cutout)) : null;

        for (int i = 0; i < ModelQuadFacing.COUNT; i++) {
            int poff = offset;
            if (solid != null) {
                offset += copyRange(
                        solid,
                        solidRanges[i * 2],
                        solidRanges[i * 2 + 1],
                        outPtr + offset * 4L * outStride,
                        formatSize,
                        outStride,
                        min,
                        max
                );
            }
            if (cutout != null) {
                offset += copyRange(
                        cutout,
                        cutoutRanges[i * 2],
                        cutoutRanges[i * 2 + 1],
                        outPtr + offset * 4L * outStride,
                        formatSize,
                        outStride,
                        min,
                        max
                );
            }
            outOffsets[i] = (short) (offset - poff);
        }

        if (offset*4*outStride != output.getLength()) {
            var section = section(result);
            throw new IllegalStateException("Nvidium bad build result got " + offset*4*outStride + " instead of " + output.getLength() + " at " +
                    section.getChunkX() + " " + section.getChunkY() + " " + section.getChunkZ());
        }
    }

    private static float decodePosition(short v) {
        return Short.toUnsignedInt(v)*(1f/2048.0f)-8.0f;
    }

    private static float scalePos(int pos) {
        float vertexScale = 32f / (float)((1<<20)-1);
        return (((float)pos) * vertexScale) - 8;
    }

    private static void updateSectionBounds(Vector3i min, Vector3i max, long vertex) {
        float x, y, z;

        if (Nvidium.sodiumVertexFormat()) {
            int hi = MemoryUtil.memGetInt(vertex);
            int lo = MemoryUtil.memGetInt(vertex + 4);

            x = scalePos((((hi >> 0) & 0x3FF) << 10) | ((lo >> 0) & 0x3FF));
            y = scalePos((((hi >> 10) & 0x3FF) << 10) | ((lo >> 10) & 0x3FF));
            z = scalePos((((hi >> 20) & 0x3FF) << 10) | ((lo >> 20) & 0x3FF));

        } else {
            x = decodePosition(MemoryUtil.memGetShort(vertex));
            y = decodePosition(MemoryUtil.memGetShort(vertex + 2));
            z = decodePosition(MemoryUtil.memGetShort(vertex + 4));
        }

        updateSectionBounds(min, max, x, y, z);
    }

    private static void updateSectionBounds(Vector3i min, Vector3i max, float x, float y, float z) {
        min.x = (int) Math.min(min.x, Math.floor(x));
        min.y = (int) Math.min(min.y, Math.floor(y));
        min.z = (int) Math.min(min.z, Math.floor(z));

        max.x = (int) Math.max(max.x, Math.ceil(x));
        max.y = (int) Math.max(max.y, Math.ceil(y));
        max.z = (int) Math.max(max.z, Math.ceil(z));
    }
}
