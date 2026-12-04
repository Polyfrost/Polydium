/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/managers/SectionManager.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.managers;

import it.unimi.dsi.fastutil.longs.*;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.MeshWorldRenderer;
import org.polyfrost.polydium.mesh.config.TranslucencySortingLevel;
import org.polyfrost.polydium.mesh.buffers.MeshDevice;
import org.polyfrost.polydium.mesh.sodiumCompat.IRepackagedResult;
import org.polyfrost.polydium.mesh.sodiumCompat.SodiumResultCompatibility;
import org.polyfrost.polydium.mesh.util.BufferArena;
import org.polyfrost.polydium.mesh.util.SegmentedManager;
import org.polyfrost.polydium.mesh.buffers.UploadStream;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkSortOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.util.NativeBuffer;
import net.minecraft.core.SectionPos;
import org.joml.Vector3i;
import org.joml.Vector4i;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;

import static org.polyfrost.polydium.mesh.Nvidium.LOGGER;

public class SectionManager {
    public static final int SECTION_SIZE = 32 + 16;

    private final RegionManager regionManager;

    private final Long2IntOpenHashMap section2id = new Long2IntOpenHashMap();
    private final Long2IntOpenHashMap section2terrain = new Long2IntOpenHashMap();
    private final Long2IntOpenHashMap section2index = new Long2IntOpenHashMap();
    private final Long2IntOpenHashMap section2idxDataCount = new Long2IntOpenHashMap();

    private final int quadVertexSize;
    public final UploadStream uploadStream;
    public final BufferArena terrainAreana;

    private final Long2ObjectOpenHashMap<int[]> translucencyQuadCounts = new Long2ObjectOpenHashMap<int[]>();

    private final MeshDevice device;

    private final LongSet hiddenSectionKeys = new LongOpenHashSet();
    private final MeshWorldRenderer worldRenderer;

    public SectionManager(MeshDevice device, long fallbackMemorySize, UploadStream uploadStream, int quadVertexSize, MeshWorldRenderer worldRenderer) {
        this(device, 1, fallbackMemorySize, uploadStream, quadVertexSize, worldRenderer);
    }

    public SectionManager(MeshDevice device, int terrainBuffers, long terrainBufferBytes, UploadStream uploadStream, int quadVertexSize, MeshWorldRenderer worldRenderer) {
        int maxRegions = Nvidium.VULKAN ? 8192 : 50_000;

        this.device = device;
        this.uploadStream = uploadStream;
        this.worldRenderer = worldRenderer;

        this.quadVertexSize = quadVertexSize;

        this.terrainAreana = new BufferArena(device, terrainBuffers, terrainBufferBytes, quadVertexSize);
        this.regionManager = new RegionManager(device, maxRegions, maxRegions * 256, uploadStream, worldRenderer::enqueueRegionSort);

        this.section2id.defaultReturnValue(-1);
        this.section2terrain.defaultReturnValue(-1);
        this.section2index.defaultReturnValue(-1);

        this.translucencyQuadCounts.defaultReturnValue(null);
    }

    public void uploadIndexBuffer(IntBuffer indexBuffer, int[] quadCountData, long upload) {
        int quadOffset = 0;
        for (var facing : ModelQuadFacing.values()) {
            for (int i = 0; i < quadCountData[facing.ordinal()]; i++) {
                int idx = (indexBuffer.get((quadOffset + i) * 6) / 4) + quadOffset;
                MemoryUtil.memPutInt(upload + (long)(quadOffset + i) * 4, idx);
            }
            quadOffset += quadCountData[facing.ordinal()];
        }
    }

    public void uploadChunkSort(ChunkSortOutput sortOutput) {
        //? if >= 1.21.8 || < 1.21.4 {
        if (sortOutput.getSorter() == null) {
            return;
        }
        NativeBuffer indexBuffer = sortOutput.getSorter().getIndexBuffer();
        //?} else
        /*NativeBuffer indexBuffer = sortOutput.getIndexBuffer();*/
        if (indexBuffer == null) {
            return;
        }

        RenderSection section = SodiumResultCompatibility.section(sortOutput);
        long sectionKey = SectionPos.asLong(section.getChunkX(), section.getChunkY(), section.getChunkZ());
        var quadCountData = this.translucencyQuadCounts.get(sectionKey);
        if (quadCountData == null) {
            return;
        }

        if (quadCountData[7] * 6 * 4 != indexBuffer.getLength()) {
            LOGGER.error("ChunkSortOutput integrity check failed at {} {} {}, aborting (totalQuads={};indexBuffer={})",
                    section.getChunkX(), section.getChunkY(), section.getChunkZ(), quadCountData[7], indexBuffer.getLength() / 24);
            return;
        }

        int indexDataAddress;
        {
            var idxBufferLength = ((indexBuffer.getLength() / 6) + (quadVertexSize - 1)) / quadVertexSize;
            IntBuffer idxBuffer = indexBuffer.getDirectBuffer().asIntBuffer();

            indexDataAddress = this.section2index.get(sectionKey);
            if (indexDataAddress != -1 && !this.terrainAreana.canReuse(indexDataAddress, idxBufferLength)) {
                this.section2index.remove(sectionKey);
                this.section2idxDataCount.remove(sectionKey);
                this.terrainAreana.free(indexDataAddress);
                indexDataAddress = -1;
            }

            if (indexDataAddress == -1) {
                indexDataAddress = this.terrainAreana.allocQuads(idxBufferLength);
            }

            if (indexDataAddress == SegmentedManager.SIZE_LIMIT) {
                Nvidium.dropped(1, "terrain memory full, translucent section skipped (used " + this.terrainAreana.getUsedMB() + " MB of " + this.worldRenderer.getMaxGeometryMemory() + " MB)");
                deleteSection(sectionKey);
                return;
            }

            this.section2index.put(sectionKey, indexDataAddress);
            this.section2idxDataCount.put(sectionKey, indexBuffer.getLength() / 24);

            long upload = terrainAreana.upload(uploadStream, indexDataAddress);
            uploadIndexBuffer(idxBuffer, quadCountData, upload);
        }

        int sectionIdx = this.section2id.get(sectionKey);
        if (sectionIdx == -1) {
            LOGGER.error("Got translucency data but no section found for {}", sectionKey);
            return;
        }

        long metadata = regionManager.setSectionData(sectionIdx);
        metadata += 32 + 4;
        MemoryUtil.memPutInt(metadata, indexDataAddress * quadVertexSize);
    }

    public void uploadChunkBuildResult(ChunkBuildOutput result) {
        var output = ((IRepackagedResult)result).getOutput();

        RenderSection section = SodiumResultCompatibility.section(result);
        long sectionKey = SectionPos.asLong(section.getChunkX(), section.getChunkY(), section.getChunkZ());

        if (output == null || output.quads() == 0) {
            deleteSection(sectionKey);
            return;
        }

        int translucentQuadCount = 0;
        var translucentData = result.meshes.get(DefaultTerrainRenderPasses.TRANSLUCENT);
        if (translucentData != null) {
            int[] quadOffsets = new int[8];
            int[] segments = SodiumResultCompatibility.vertexSegments(translucentData);
            for (int i = 0; i < ModelQuadFacing.COUNT; i++) {
                var count = segments[i * 2];
                var facing = segments[i * 2 + 1];
                if (count > 0) {
                    quadOffsets[facing] = count / 4;
                    quadOffsets[7] += count / 4;
                }
            }
            translucencyQuadCounts.put(sectionKey, quadOffsets);
            translucentQuadCount = quadOffsets[7];
        }

        int terrainAddress;
        {
            terrainAddress = this.section2terrain.get(sectionKey);
            if (terrainAddress != -1 && !this.terrainAreana.canReuse(terrainAddress, output.quads())) {
                this.section2terrain.remove(sectionKey);
                this.terrainAreana.free(terrainAddress);
                terrainAddress = -1;
            }

            if (terrainAddress == -1) {
                terrainAddress = this.terrainAreana.allocQuads(output.quads());
            }

            if (terrainAddress == SegmentedManager.SIZE_LIMIT) {
                Nvidium.dropped(1, "terrain memory full, section skipped (used " + this.terrainAreana.getUsedMB() + " MB of " + this.worldRenderer.getMaxGeometryMemory() + " MB)");
                deleteSection(sectionKey);
                return;
            }

            this.section2terrain.put(sectionKey, terrainAddress);

            long geometryUpload = terrainAreana.upload(uploadStream, terrainAddress);
            MemoryUtil.memCopy(MemoryUtil.memAddress(output.geometry().getDirectBuffer()), geometryUpload, output.geometry().getLength());
        }

        int sectionIdx = this.section2id.get(sectionKey);
        if (sectionIdx == -1) {
            sectionIdx = this.regionManager.allocateSection(section.getChunkX(), section.getChunkY(), section.getChunkZ());
            if (sectionIdx == -1) {
                Nvidium.dropped(1, "all " + this.regionManager.maxRegions() + " regions in use, section skipped");
                this.terrainAreana.free(this.section2terrain.remove(sectionKey));
                this.translucencyQuadCounts.remove(sectionKey);
                return;
            }
            this.section2id.put(sectionKey, sectionIdx);
        }

        long metadata = regionManager.setSectionData(sectionIdx);
        boolean hideSectionBitSet = this.hiddenSectionKeys.contains(sectionKey);
        Vector3i min = output.min();
        Vector3i size = output.size();

        int px = section.getChunkX()<<8 | size.x<<4 | min.x;
        int py = (section.getChunkY()&0x1FF)<<8 | size.y<<4 | min.y | (hideSectionBitSet?1<<17:0) | ((regionManager.getSectionRefId(sectionIdx))<<18) | (output.overhang()?1<<26:0);
        int pz = section.getChunkZ()<<8 | size.z<<4 | min.z;
        int pw = terrainAddress;
        new Vector4i(px, py, pz, pw).getToAddress(metadata);
        metadata += 4*4;

        for (int i = 0; i < 4; i++) {
            int geo = (output.offsets()[i*2]&0xffff)|(output.offsets()[i*2+1]&0xffff)<<16;
            MemoryUtil.memPutInt(metadata, geo);
            metadata += 4;
        }
        MemoryUtil.memPutInt(metadata, output.offsets()[7]);
        metadata += 4;

        if (Nvidium.config.translucency_sorting_level == TranslucencySortingLevel.SODIUM) {
            if (SodiumResultCompatibility.containsNewIndexData(result)) {
                MemoryUtil.memPutInt(metadata, -1);

                int idxIndex = this.section2index.remove(sectionKey);
                if (idxIndex != -1) {
                    this.terrainAreana.free(idxIndex);
                }
            } else {
                int trIdx = this.section2index.get(sectionKey);

                if (this.section2idxDataCount.get(sectionKey) != translucentQuadCount) {
                    MemoryUtil.memPutInt(metadata, -1);
                    int idxIndex = this.section2index.remove(sectionKey);
                    if (idxIndex != -1) {
                        this.terrainAreana.free(idxIndex);
                    }
                } else {
                    MemoryUtil.memPutInt(metadata, (trIdx != -1 ? trIdx * quadVertexSize : -1));
                }
            }
        }
    }

    public void setHideBit(int x, int y, int z, boolean hide) {
        long sectionKey = SectionPos.asLong(x, y, z);

        if (hide) {
            if (!this.hiddenSectionKeys.add(sectionKey)) {
                return;
            }
        } else {
            if (!this.hiddenSectionKeys.remove(sectionKey)) {
                return;
            }
        }

        int sectionId = this.section2id.get(sectionKey);
        if (sectionId != -1) {
            long metadata = this.regionManager.setSectionData(sectionId);
            MemoryUtil.memPutInt(metadata + 4, (MemoryUtil.memGetInt(metadata + 4)&~(1<<17))| (hide?1:0)<<17);
        }
    }

    public void deleteSection(RenderSection section) {
        deleteSection(SectionPos.asLong(section.getChunkX(), section.getChunkY(), section.getChunkZ()));
    }

    private void deleteSection(long sectionKey) {
        int sectionIdx = this.section2id.remove(sectionKey);
        if (sectionIdx != -1) {
            int terrainIndex = this.section2terrain.remove(sectionKey);
            if (terrainIndex != -1) {
                this.terrainAreana.free(terrainIndex);
            }
            this.section2idxDataCount.remove(sectionKey);
            int indexIdx = this.section2index.remove(sectionKey);
            if (indexIdx != -1) {
                this.terrainAreana.free(indexIdx);
            }
            this.translucencyQuadCounts.remove(sectionKey);
            this.regionManager.removeSection(sectionIdx);
        }
    }

    public void destroy() {
        this.regionManager.destroy();
        this.terrainAreana.delete();
    }

    public void commitChanges() {
        this.regionManager.commitChanges();
    }

    public RegionManager getRegionManager() {
        return regionManager;
    }

    public void removeRegionById(int regionId) {
        if (!this.regionManager.regionExists(regionId)) return;
        long rk = this.regionManager.regionIdToKey(regionId);
        int X = SectionPos.x(rk)<<3;
        int Y = SectionPos.y(rk)<<2;
        int Z = SectionPos.z(rk)<<3;
        for (int x = X; x < X+8; x++) {
            for (int y = Y; y < Y+4; y++) {
                for (int z = Z; z < Z+8; z++) {
                    this.deleteSection(SectionPos.asLong(x, y, z));
                }
            }
        }
    }
}

