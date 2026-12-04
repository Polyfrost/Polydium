/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/RenderPipeline.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.gl;

import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.SodiumSectionMask;

//? if >= 1.21.11
import com.mojang.renderpearl.api.textures.GpuSampler;
//? if >= 26.3
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import it.unimi.dsi.fastutil.ints.*;
import org.polyfrost.polydium.mesh.config.MeshOcclusion;
import org.polyfrost.polydium.mesh.config.StatisticsLoggingLevel;
import org.polyfrost.polydium.mesh.config.TranslucencySortingLevel;
import org.polyfrost.polydium.mesh.gl.RenderDevice;
import org.polyfrost.polydium.mesh.buffers.IDeviceMappedBuffer;
import org.polyfrost.polydium.mesh.managers.RegionManager;
import org.polyfrost.polydium.mesh.gl.RegionVisibilityTracker;
import org.polyfrost.polydium.mesh.managers.SectionManager;
import org.polyfrost.polydium.mesh.mixin.minecraft.TextureAtlasAccessor;
import org.polyfrost.polydium.mesh.gl.renderers.*;
import org.polyfrost.polydium.mesh.gl.util.*;
import org.polyfrost.polydium.mesh.util.*;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
//? if >= 26.2 {
import net.caffeinemc.mods.sodium.client.gpu.GPULimits;
//?} else
/*import net.caffeinemc.mods.sodium.client.gl.device.GLRenderDevice;*/
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.impl.CompactChunkVertex;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
//? if >= 1.21.8
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Minecraft;
//? if >= 1.21.11
import net.minecraft.client.TextureFilteringMethod;
//? if >= 26.3
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.joml.*;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.system.MemoryUtil;

import java.lang.Math;
import java.util.BitSet;
import java.util.List;

import static org.polyfrost.polydium.mesh.gl.buffers.PersistentSparseAddressableBuffer.alignUp;
import static org.lwjgl.opengl.ARBDirectStateAccess.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30C.GL_R8UI;
import static org.lwjgl.opengl.GL30C.GL_RED_INTEGER;
import static org.lwjgl.opengl.GL42.*;
import static org.lwjgl.opengl.GL43C.GL_SHADER_STORAGE_BARRIER_BIT;
import static org.lwjgl.opengl.NVRepresentativeFragmentTest.GL_REPRESENTATIVE_FRAGMENT_TEST_NV;
import static org.lwjgl.opengl.NVUniformBufferUnifiedMemory.GL_UNIFORM_BUFFER_ADDRESS_NV;
import static org.lwjgl.opengl.NVUniformBufferUnifiedMemory.GL_UNIFORM_BUFFER_UNIFIED_NV;
import static org.lwjgl.opengl.NVVertexBufferUnifiedMemory.*;

public class RenderPipeline {
    public static final int GL_DRAW_INDIRECT_UNIFIED_NV = 0x8F40;
    public static final int GL_DRAW_INDIRECT_ADDRESS_NV = 0x8F41;

    private final RenderDevice device;
    private final UploadingBufferStream uploadStream;
    private final DownloadTaskStream downloadStream;

    private final SectionManager sectionManager;

    public final RegionVisibilityTracker regionVisibilityTracking;

    private PrimaryTerrainRasterizer terrainRasterizer;
    private RegionRasterizer regionRasterizer;
    private SectionRasterizer sectionRasterizer;
    private TemporalTerrainRasterizer temporalRasterizer;
    private TranslucentTerrainRasterizer translucencyTerrainRasterizer;
    private SortRegionSectionPhase regionSectionSorter;
    private CmdBufferBuilder cmdBufferBuilder;

    private final IDeviceMappedBuffer sceneUniform;
    private static final int SCENE_SIZE = (int) alignUp(
                    4*4*4 +
                    4*4*4 +
                    4*4 +
                    4*4 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    8 +
                    4*2 +
                    4*4 +
                    2*4 +
                    2*4 +
                    4*2 +
                    4*2 +
                    4 +
                    2 +
                    1
            , 2);

    private final IDeviceMappedBuffer regionVisibility;
    private final IDeviceMappedBuffer sectionVisibility;
    private final IDeviceMappedBuffer sectionIndices;
    private final IDeviceMappedBuffer terrainCommandBuffer;
    private final IDeviceMappedBuffer translucencyCommandBuffer;
    private final IDeviceMappedBuffer temporalCommandBuffer;
    private final IDeviceMappedBuffer regionSortingList;
    private final IDeviceMappedBuffer statisticsBuffer;
    private final IDeviceMappedBuffer transformationArray;
    private final IDeviceMappedBuffer originOffsetArray;

    private final BitSet regionVisibilityTracker;

    private final IntSet regionsToSort = new IntOpenHashSet();

    private static final class Statistics {
        public int frustumCount;
        public int regionCount;
        public int sectionCount;
        public int quadCount;
        public int cullCount;
    }

    private final Statistics stats;

    public RenderPipeline(RenderDevice device, UploadingBufferStream uploadStream, DownloadTaskStream downloadStream, SectionManager sectionManager) {
        this.device = device;
        this.uploadStream = uploadStream;
        this.downloadStream = downloadStream;
        this.sectionManager = sectionManager;
        this.compiledForFog = Nvidium.config.render_fog;
        this.sodiumOcclusion = Nvidium.config.mesh_occlusion == MeshOcclusion.SODIUM;
        Nvidium.lastDrawnSections = -1;

        try {
            terrainRasterizer = new PrimaryTerrainRasterizer();
            regionRasterizer = new RegionRasterizer();
            sectionRasterizer = new SectionRasterizer();
            temporalRasterizer = new TemporalTerrainRasterizer();
            translucencyTerrainRasterizer = new TranslucentTerrainRasterizer();
            regionSectionSorter = new SortRegionSectionPhase();
            cmdBufferBuilder = new CmdBufferBuilder();

            int maxRegions = sectionManager.getRegionManager().maxRegions();

            sceneUniform = device.createDeviceOnlyMappedBuffer(SCENE_SIZE + maxRegions*2L);
            regionVisibility = device.createDeviceOnlyMappedBuffer(maxRegions);
            sectionVisibility = device.createDeviceOnlyMappedBuffer(maxRegions * 256L);
            sectionIndices = device.createDeviceOnlyMappedBuffer(maxRegions * 256L * 3L);
            terrainCommandBuffer = device.createDeviceOnlyMappedBuffer(maxRegions*8L);
            translucencyCommandBuffer = device.createDeviceOnlyMappedBuffer(maxRegions*8L);
            temporalCommandBuffer = device.createDeviceOnlyMappedBuffer(maxRegions*8L);
            regionSortingList = device.createDeviceOnlyMappedBuffer(maxRegions*2L);
            this.transformationArray = device.createDeviceOnlyMappedBuffer(RegionManager.MAX_TRANSFORMATION_COUNT * (4*4*4));
            this.originOffsetArray = device.createDeviceOnlyMappedBuffer(RegionManager.MAX_TRANSFORMATION_COUNT * 8);

            regionVisibilityTracker = new BitSet(maxRegions);
            regionVisibilityTracking = new RegionVisibilityTracker(downloadStream, maxRegions);

            statisticsBuffer = device.createDeviceOnlyMappedBuffer(4*4);
            stats = new Statistics();

            {
                long ptr = this.uploadStream.upload(this.transformationArray, 0, RegionManager.MAX_TRANSFORMATION_COUNT * (4*4*4));
                var transform = new Matrix4f().identity();
                for (int i = 0; i < RegionManager.MAX_TRANSFORMATION_COUNT; i++) {
                    transform.getToAddress(ptr);
                    ptr += 4*4*4;
                }
            }
            nglClearNamedBufferData(this.originOffsetArray.getId(), GL_R8UI, GL_RED_INTEGER, GL_UNSIGNED_BYTE, 0);
        } catch (Throwable throwable) {
            try {
                delete();
            } catch (Throwable cleanup) {
                throwable.addSuppressed(cleanup);
            }
            throw throwable;
        }

    }

    public void setTransformation(int id, Matrix4fc transform) {
        if (id < 0 || id >= RegionManager.MAX_TRANSFORMATION_COUNT) {
            throw new IllegalArgumentException("Id out of bounds: " + id);
        }
        long ptr = this.uploadStream.upload(this.transformationArray, id * (4*4*4), 4*4*4);
        transform.getToAddress(ptr);
    }

    public void setOrigin(int id, int x, int y, int z) {
        if (id < 0 || id >= RegionManager.MAX_TRANSFORMATION_COUNT) {
            throw new IllegalArgumentException("Id out of bounds: " + id);
        }
        long ptr = this.uploadStream.upload(this.originOffsetArray, id * 8, 8);
        long pos = 0;
        pos |= x&0x1ffffff;
        pos |= ((long)(z&0x1ffffff))<<25;
        pos |= ((long)(y&0x3fff))<<50;

        MemoryUtil.memPutLong(ptr, pos);
    }

    private int prevRegionCount;
    private int frameId;
    private boolean compiledForFog = false;
    private boolean sodiumOcclusion;

    public void renderFrame(TerrainRenderPass pass, Viewport viewport, FogParameters fogParameters, ChunkRenderMatrices crm, double px, double py, double pz, GpuSampler terrainSampler) {
        if (sectionManager.getRegionManager().regionCount() == 0) {
            prevRegionCount = 0;
            return;
        }

        final int DEBUG_RENDER_LEVEL = 0;
        final boolean WRITE_DEPTH = false;

        Vector3i blockPos = new Vector3i(((int)Math.floor(px)), ((int)Math.floor(py)), ((int)Math.floor(pz)));
        Vector3i chunkPos = new Vector3i(blockPos.x>>4,blockPos.y>>4,blockPos.z>>4);

        int screenWidth = Minecraft.getInstance().getWindow().getWidth();
        int screenHeight = Minecraft.getInstance().getWindow().getHeight();

        var textureAtlas = (TextureAtlasAccessor) Minecraft.getInstance()
                .getTextureManager()
                .getTexture(TextureAtlas.LOCATION_BLOCKS);

        //? if >= 26.2 {
        double subTexelPrecision = (1 << GPULimits.getSubTexelPrecisionBits());
        //?} else
        /*double subTexelPrecision = (1 << GLRenderDevice.INSTANCE.getSubTexelPrecisionBits());*/
        double subTexelOffset = 1.0f / CompactChunkVertex.TEXTURE_MAX_VALUE;

        float subTexelWidth = (float)(subTexelOffset - (((1.0D / textureAtlas.nvidium$getWidth()) / subTexelPrecision)));
        float subTexelHeight = (float)(subTexelOffset - (((1.0D / textureAtlas.nvidium$getHeight()) / subTexelPrecision)));

        int visibleRegions = 0;

        long queryAddr = 0;
        var rm = sectionManager.getRegionManager();

        short[] regionMap;
        {

            IntSortedSet regions = new IntAVLTreeSet();
            for (int i = 0; i < rm.maxRegionIndex(); i++) {
                if (!rm.regionExists(i)) continue;
                if ((Nvidium.config.region_keep_distance != 257 && Nvidium.config.region_keep_distance != 32 &&
                        Nvidium.config.region_keep_distance > Minecraft.getInstance().options.getEffectiveRenderDistance())
                        && !rm.withinSquare(Nvidium.config.region_keep_distance+4, i, chunkPos.x, chunkPos.y, chunkPos.z)) {
                    removeRegion(i);
                    continue;
                }

                if (rm.isRegionVisible(viewport, i)) {
                    regions.add(((rm.distance(i, chunkPos.x, chunkPos.y, chunkPos.z))<<16)|i);
                    visibleRegions++;
                    regionVisibilityTracker.set(i);

                    if (rm.isRegionInACameraAxis(i, px, py, pz)) {
                        regionsToSort.add(i);
                    }

                } else {
                    if (regionVisibilityTracker.get(i)) {
                        if (Nvidium.config.enable_temporal_coherence && !sodiumOcclusion) {
                            nglClearNamedBufferSubData(sectionVisibility.getId(), GL_R8UI, (long) i << 8, 255, GL_RED_INTEGER, GL_UNSIGNED_BYTE, 0);
                        }
                    }
                    regionVisibilityTracker.clear(i);
                }

            }

            regionMap = new short[regions.size()];
            if (visibleRegions == 0) {
                prevRegionCount = 0;
                return;
            }
            long addr = uploadStream.upload(sceneUniform, SCENE_SIZE, visibleRegions*2);
            queryAddr = addr;
            int j = 0;
            for (int i : regions) {
                regionMap[j] = (short) i;
                MemoryUtil.memPutShort(addr+((long) j <<1), (short) i);
                j++;
            }

            if (Nvidium.config.statistics_level != StatisticsLoggingLevel.NONE) {
                stats.frustumCount = regions.size();
            }
        }

        {
            Vector3f delta = new Vector3f((float) (px-(chunkPos.x<<4)), (float) (py-(chunkPos.y<<4)), (float) (pz-(chunkPos.z<<4)));
            delta.negate();
            long addr = uploadStream.upload(sceneUniform, 0, SCENE_SIZE);
            new Matrix4f(crm.projection())
                    .mul(crm.modelView())
                    .translate(delta)
                    .getToAddress(addr);
            addr += 4*4*4;
            if (this.compiledForFog) {
                new Matrix4f(crm.projection())
                        .mul(crm.modelView())
                        .invert()
                        .getToAddress(addr);
                addr += 4*4*4;
            }
            new Vector4i(chunkPos.x, chunkPos.y, chunkPos.z, 0).getToAddress(addr);
            addr += 16;
            new Vector4f(delta,0).getToAddress(addr);
            addr += 16;
            MemoryUtil.memPutLong(addr, sceneUniform.getDeviceAddress() + SCENE_SIZE);
            addr += 8;
            MemoryUtil.memPutLong(addr, sectionManager.getRegionManager().getRegionBufferAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, sectionManager.getRegionManager().getSectionBufferAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, regionVisibility.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, sectionVisibility.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, sectionIndices.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, terrainCommandBuffer.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, translucencyCommandBuffer.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, temporalCommandBuffer.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, regionSortingList.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, sectionManager.terrainAreana.buffer.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, sectionManager.terrainAreana.buffer.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, this.transformationArray.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, this.originOffsetArray.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutLong(addr, statisticsBuffer == null?0:statisticsBuffer.getDeviceAddress());
            addr += 8;
            MemoryUtil.memPutFloat(addr, ((float)screenWidth)/2);
            addr += 4;
            MemoryUtil.memPutFloat(addr, ((float)screenHeight)/2);
            addr += 4;
            new Vector4f(fogParameters.red(), fogParameters.green(), fogParameters.blue(), fogParameters.alpha()).getToAddress(addr);
            addr += 16;
            new Vector2f(fogParameters.environmentalStart(), fogParameters.environmentalEnd()).getToAddress(addr);
            addr += 8;
            new Vector2f(fogParameters.renderStart(), fogParameters.renderEnd()).getToAddress(addr);
            addr += 8;
            MemoryUtil.memPutFloat(addr, subTexelWidth);
            addr += 4;
            MemoryUtil.memPutFloat(addr, subTexelHeight);
            addr += 4;
            MemoryUtil.memPutFloat(addr, 1.0f / textureAtlas.nvidium$getWidth());
            addr += 4;
            MemoryUtil.memPutFloat(addr, 1.0f / textureAtlas.nvidium$getHeight());
            addr += 4;
            int flags = 0;
            flags |= SodiumClientMod.options().performance.useBlockFaceCulling?1:0;
            //? if >= 1.21.11 {
            if (Minecraft.getInstance().options.textureFiltering().get() == TextureFilteringMethod.RGSS)
                flags |= 2;
            //?}
            MemoryUtil.memPutInt(addr, flags);
            addr += 4;
            MemoryUtil.memPutShort(addr, (short) visibleRegions);
            addr += 2;
            MemoryUtil.memPutByte(addr, (byte) (frameId++));
        }

        if (Nvidium.config.translucency_sorting_level == TranslucencySortingLevel.NONE) {
            regionsToSort.clear();
        }

        int regionSortSize = this.regionsToSort.size();

        if (regionSortSize != 0){
            long regionSortUpload = uploadStream.upload(regionSortingList, 0, regionSortSize * 2);
            for (int region : regionsToSort) {
                MemoryUtil.memPutShort(regionSortUpload, (short) region);
                regionSortUpload += 2;
            }
            regionsToSort.clear();
        }

        if (sodiumOcclusion) {
            SodiumSectionMask.cull(crm, px, py, pz);
            SodiumSectionMask.fill(rm, uploadStream.upload(sectionVisibility, 0, (long) visibleRegions * SodiumSectionMask.MASK_BYTES), regionMap, visibleRegions);
        }

        sectionManager.commitChanges();
        uploadStream.commit();

        TickableManager.TickAll();

        glEnableClientState(GL_UNIFORM_BUFFER_UNIFIED_NV);
        glEnableClientState(GL_VERTEX_ATTRIB_ARRAY_UNIFIED_NV);
        glEnableClientState(GL_ELEMENT_ARRAY_UNIFIED_NV);
        glEnableClientState(GL_DRAW_INDIRECT_UNIFIED_NV);
        glBufferAddressRangeNV(GL_UNIFORM_BUFFER_ADDRESS_NV, 0, sceneUniform.getDeviceAddress(), SCENE_SIZE);

        if (prevRegionCount != 0 && !sodiumOcclusion) {
            glEnable(GL_DEPTH_TEST);
            terrainRasterizer.raster(pass, prevRegionCount, terrainCommandBuffer.getDeviceAddress(), terrainSampler);
            glMemoryBarrier(GL_FRAMEBUFFER_BARRIER_BIT);
        }

        if (regionSortSize != 0) {
            glMemoryBarrier(GL_SHADER_STORAGE_BARRIER_BIT);
            regionSectionSorter.dispatch(regionSortSize);
            glMemoryBarrier(GL_SHADER_STORAGE_BARRIER_BIT);
        }

        if (sodiumOcclusion) {
            glMemoryBarrier(GL_SHADER_STORAGE_BARRIER_BIT);
            cmdBufferBuilder.dispatch(visibleRegions);
            glMemoryBarrier(GL_SHADER_STORAGE_BARRIER_BIT | GL_COMMAND_BARRIER_BIT);
            prevRegionCount = visibleRegions;

            glEnable(GL_DEPTH_TEST);
            terrainRasterizer.raster(pass, visibleRegions, terrainCommandBuffer.getDeviceAddress(), terrainSampler);
            glMemoryBarrier(GL_FRAMEBUFFER_BARRIER_BIT);
        } else {
            glEnable(GL_DEPTH_TEST);
            //? if >= 26.2 {
            glDepthFunc(GL_GEQUAL);
            //?} else
            /*glDepthFunc(GL_LEQUAL);*/
            glDepthMask(false);
            if (DEBUG_RENDER_LEVEL == 1 && WRITE_DEPTH) {
                glDepthMask(true);
            }
            if (DEBUG_RENDER_LEVEL != 1) {
                glColorMask(false, false, false, false);
            }
            if (DEBUG_RENDER_LEVEL == 0)
            {
                glEnable(GL_REPRESENTATIVE_FRAGMENT_TEST_NV);
            }

            regionRasterizer.raster(visibleRegions);

            if (DEBUG_RENDER_LEVEL == 1) {
                glColorMask(false, false, false, false);
            }

            glMemoryBarrier(GL_SHADER_STORAGE_BARRIER_BIT);

            if (DEBUG_RENDER_LEVEL == 2) {
                glColorMask(true, true, true, true);
            }
            if (DEBUG_RENDER_LEVEL == 2 && WRITE_DEPTH) {
                glDepthMask(true);
            }

            sectionRasterizer.raster(visibleRegions);
            glDisable(GL_REPRESENTATIVE_FRAGMENT_TEST_NV);
            glDepthMask(true);
            glColorMask(true, true, true, true);

            glMemoryBarrier(GL_SHADER_STORAGE_BARRIER_BIT);
            cmdBufferBuilder.dispatch(visibleRegions);
            glMemoryBarrier(GL_SHADER_STORAGE_BARRIER_BIT);
            glMemoryBarrier(GL_COMMAND_BARRIER_BIT);

            prevRegionCount = visibleRegions;

            if (Nvidium.config.enable_temporal_coherence) {
                glMemoryBarrier(GL_COMMAND_BARRIER_BIT);
                temporalRasterizer.raster(pass, visibleRegions, temporalCommandBuffer.getDeviceAddress(), terrainSampler);
            } else {
                terrainRasterizer.raster(pass, visibleRegions, terrainCommandBuffer.getDeviceAddress(), terrainSampler);
            }
        }

        {
            glDepthMask(false);
            glColorMask(false, false, false, false);
            glEnable(GL_REPRESENTATIVE_FRAGMENT_TEST_NV);

            regionVisibilityTracking.computeVisibility(visibleRegions, regionVisibility, regionMap);

            glDisable(GL_REPRESENTATIVE_FRAGMENT_TEST_NV);
            glDepthMask(true);
            glColorMask(true, true, true, true);
        }

        glDisableClientState(GL_UNIFORM_BUFFER_UNIFIED_NV);
        glDisableClientState(GL_VERTEX_ATTRIB_ARRAY_UNIFIED_NV);
        glDisableClientState(GL_ELEMENT_ARRAY_UNIFIED_NV);
        glDisableClientState(GL_DRAW_INDIRECT_UNIFIED_NV);
        //? if >= 26.2 {
        glDepthFunc(GL11C.GL_GEQUAL);
        //?} else
        /*glDepthFunc(GL11C.GL_LEQUAL);*/

    }

    void enqueueRegionSort(int regionId) {
        this.regionsToSort.add(regionId);
    }

    private void removeRegion(int id) {
        sectionManager.removeRegionById(id);
        regionVisibilityTracking.resetRegion(id);
    }

    public boolean removeARegion() {
        int id = regionVisibilityTracking.findMostLikelyLeastSeenRegion(sectionManager.getRegionManager().maxRegionIndex());
        if (id == -1) {
            return false;
        }
        removeRegion(id);
        return true;
    }

    //? if >= 26.3 {
    public void renderTranslucent(TerrainRenderPass pass, FrontendRenderPass renderPass, GpuSampler terrainSampler, OitStage stage) {
    //?} else {
    /*public void renderTranslucent(TerrainRenderPass pass, GpuSampler terrainSampler) {
    *///?}
        glEnableClientState(GL_UNIFORM_BUFFER_UNIFIED_NV);
        glEnableClientState(GL_VERTEX_ATTRIB_ARRAY_UNIFIED_NV);
        glEnableClientState(GL_ELEMENT_ARRAY_UNIFIED_NV);
        glEnableClientState(GL_DRAW_INDIRECT_UNIFIED_NV);
        glBufferAddressRangeNV(GL_UNIFORM_BUFFER_ADDRESS_NV, 0, sceneUniform.getDeviceAddress(), SCENE_SIZE);

        {
            glEnable(GL_DEPTH_TEST);
            //? if >= 26.3 {
            translucencyTerrainRasterizer.raster(pass, renderPass, prevRegionCount, translucencyCommandBuffer.getDeviceAddress(), terrainSampler, stage);
            //?} else
            /*translucencyTerrainRasterizer.raster(pass, prevRegionCount, translucencyCommandBuffer.getDeviceAddress(), terrainSampler);*/
        }

        glDisableClientState(GL_UNIFORM_BUFFER_UNIFIED_NV);
        glDisableClientState(GL_VERTEX_ATTRIB_ARRAY_UNIFIED_NV);
        glDisableClientState(GL_ELEMENT_ARRAY_UNIFIED_NV);
        glDisableClientState(GL_DRAW_INDIRECT_UNIFIED_NV);

        if (Nvidium.config.statistics_level.ordinal() > StatisticsLoggingLevel.FRUSTUM.ordinal()){
            downloadStream.download(statisticsBuffer, 0, 4*4, (addr)-> {
                stats.regionCount = MemoryUtil.memGetInt(addr);
                stats.sectionCount = MemoryUtil.memGetInt(addr+4);
                stats.quadCount = MemoryUtil.memGetInt(addr+8);
                stats.cullCount = MemoryUtil.memGetInt(addr+12);
            });
        }

        if (Nvidium.config.statistics_level.ordinal() > StatisticsLoggingLevel.FRUSTUM.ordinal()) {
            long upload = this.uploadStream.upload(statisticsBuffer, 0, 4*4);
            MemoryUtil.memSet(upload, 0, 4*4);
        }
    }

    public void delete() {
        if (regionVisibilityTracking != null) regionVisibilityTracking.delete();
        if (sceneUniform != null) sceneUniform.delete();
        if (regionVisibility != null) regionVisibility.delete();
        if (sectionVisibility != null) sectionVisibility.delete();
        if (sectionIndices != null) sectionIndices.delete();
        if (terrainCommandBuffer != null) terrainCommandBuffer.delete();
        if (translucencyCommandBuffer != null) translucencyCommandBuffer.delete();
        if (temporalCommandBuffer != null) temporalCommandBuffer.delete();
        if (regionSortingList != null) regionSortingList.delete();
        if (terrainRasterizer != null) terrainRasterizer.delete();
        if (regionRasterizer != null) regionRasterizer.delete();
        if (sectionRasterizer != null) sectionRasterizer.delete();
        if (temporalRasterizer != null) temporalRasterizer.delete();
        if (translucencyTerrainRasterizer != null) translucencyTerrainRasterizer.delete();
        if (regionSectionSorter != null) regionSectionSorter.delete();
        if (cmdBufferBuilder != null) cmdBufferBuilder.delete();
        if (transformationArray != null) transformationArray.delete();
        if (originOffsetArray != null) originOffsetArray.delete();
        if (statisticsBuffer != null) statisticsBuffer.delete();
    }

    public void addDebugInfo(List<String> info) {
        if (Nvidium.config.statistics_level != StatisticsLoggingLevel.NONE) {
            StringBuilder builder = new StringBuilder();
            builder.append("Statistics: ");
            if (Nvidium.config.statistics_level.ordinal() >= StatisticsLoggingLevel.FRUSTUM.ordinal()) {
                builder.append("F: ").append(stats.frustumCount);
            }
            if (Nvidium.config.statistics_level.ordinal() >= StatisticsLoggingLevel.REGIONS.ordinal()) {
                builder.append(", R: ").append(stats.regionCount);
            }
            if (Nvidium.config.statistics_level.ordinal() >= StatisticsLoggingLevel.SECTIONS.ordinal()) {
                builder.append(", S: ").append(stats.sectionCount);
            }
            if (Nvidium.config.statistics_level.ordinal() >= StatisticsLoggingLevel.QUADS.ordinal()) {
                builder.append(", Q: ").append(stats.quadCount);
            }
            if (Nvidium.config.statistics_level.ordinal() >= StatisticsLoggingLevel.CULL.ordinal()) {
                builder.append(", C: ").append(stats.cullCount);
            }
            info.addAll(List.of(builder.toString().split("\n")));
        }
        info.add("Primary Terrain frame time: " + String.format("%.03f", terrainRasterizer.getTiming().getAverageMs()) + "ms");
        info.add("Translucent frame time: " + String.format("%.03f", translucencyTerrainRasterizer.getTiming().getAverageMs()) + "ms");
        if (Nvidium.config.enable_temporal_coherence) {
            info.add("Temporal frame time: " + String.format("%.03f", temporalRasterizer.getTiming().getAverageMs()) + "ms");
        }
        info.add("Region Raster time: " + String.format("%.03f", regionRasterizer.getTiming().getAverageMs()) + "ms");
        info.add("Section Raster time: " + String.format("%.03f", sectionRasterizer.getTiming().getAverageMs()) + "ms");
        info.add("CmdBufferBuilder time: " + String.format("%.03f", cmdBufferBuilder.getTiming().getAverageMs()) + "ms");
        if (Nvidium.config.translucency_sorting_level != TranslucencySortingLevel.NONE) {
            info.add("SectionSorter time: " + String.format("%.03f", regionSectionSorter.getTiming().getAverageMs()) + "ms");
        }
    }

    public void reloadShaders() {
        this.compiledForFog = Nvidium.config.render_fog;
        this.sodiumOcclusion = Nvidium.config.mesh_occlusion == MeshOcclusion.SODIUM;
        terrainRasterizer.delete();
        regionRasterizer.delete();
        sectionRasterizer.delete();
        temporalRasterizer.delete();
        translucencyTerrainRasterizer.delete();
        regionSectionSorter.delete();
        cmdBufferBuilder.delete();

        terrainRasterizer = new PrimaryTerrainRasterizer();
        regionRasterizer = new RegionRasterizer();
        sectionRasterizer = new SectionRasterizer();
        temporalRasterizer = new TemporalTerrainRasterizer();
        translucencyTerrainRasterizer = new TranslucentTerrainRasterizer();
        regionSectionSorter = new SortRegionSectionPhase();
        cmdBufferBuilder = new CmdBufferBuilder();
    }
}