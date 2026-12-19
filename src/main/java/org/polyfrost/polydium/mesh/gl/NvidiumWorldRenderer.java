/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/NvidiumWorldRenderer.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.gl;

import org.polyfrost.polydium.mesh.MeshWorldRenderer;

import org.polyfrost.polydium.mesh.Nvidium;

//? if >= 1.21.11
import com.mojang.renderpearl.api.textures.GpuSampler;
//? if >= 26.3
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import org.polyfrost.polydium.mesh.config.TranslucencySortingLevel;
import org.polyfrost.polydium.mesh.gl.RenderDevice;
import org.polyfrost.polydium.mesh.managers.SectionManager;
import org.polyfrost.polydium.mesh.sodiumCompat.NvidiumCompactChunkVertex;
import org.polyfrost.polydium.mesh.sodiumCompat.SodiumResultCompatibility;
import org.polyfrost.polydium.mesh.gl.util.DownloadTaskStream;
import org.polyfrost.polydium.mesh.gl.util.UploadingBufferStream;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.BuilderTaskOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkSortOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
//? if >= 1.21.8
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Camera;
//? if >= 26.3
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.lwjgl.opengl.GL11.glGetInteger;
import static org.lwjgl.opengl.NVXGPUMemoryInfo.GL_GPU_MEMORY_INFO_CURRENT_AVAILABLE_VIDMEM_NVX;

public class NvidiumWorldRenderer implements MeshWorldRenderer {
    private static final RenderDevice device = new RenderDevice();

    private final UploadingBufferStream uploadStream;
    private final DownloadTaskStream downloadStream;

    private final SectionManager sectionManager;
    private final RenderPipeline renderPipeline;

    private long max_geometry_memory;
    private long last_sample_time;

    public NvidiumWorldRenderer() {
        //? if >= 26.2 {
        int frames = 3;
        //?} else
        /*int frames = SodiumClientMod.options().advanced.cpuRenderAheadLimit+1;*/
        try {
            this.uploadStream = new UploadingBufferStream(device, 32000000);
            this.downloadStream = new DownloadTaskStream(device, frames, 8000000);

            update_allowed_memory();
            //? if >= 26.2 {
            this.sectionManager = new SectionManager(device, max_geometry_memory*1024*1024, uploadStream, Nvidium.config.use_sodium_vertex_format ? ChunkMeshFormats.COMPACT.getVertexFormat().getVertexSize() : NvidiumCompactChunkVertex.STRIDE, this);
            //?} else
            /*this.sectionManager = new SectionManager(device, max_geometry_memory*1024*1024, uploadStream, Nvidium.config.use_sodium_vertex_format ? ChunkMeshFormats.COMPACT.getVertexFormat().getStride() : NvidiumCompactChunkVertex.STRIDE, this);*/
            this.renderPipeline = new RenderPipeline(device, uploadStream, downloadStream, sectionManager);
        } catch (Throwable throwable) {
            try {
                delete();
            } catch (Throwable cleanup) {
                throwable.addSuppressed(cleanup);
            }
            throw throwable;
        }
    }

    public void enqueueRegionSort(int regionId) {
        this.renderPipeline.enqueueRegionSort(regionId);
    }

    public void delete() {
        if (uploadStream != null) uploadStream.delete();
        if (downloadStream != null) downloadStream.delete();
        if (renderPipeline != null) renderPipeline.delete();
        if (sectionManager != null) sectionManager.destroy();
    }

    public void reloadShaders() {
        renderPipeline.reloadShaders();
    }

    public void renderFrame(TerrainRenderPass pass, Viewport viewport, FogParameters fogParameters, ChunkRenderMatrices matrices, double x, double y, double z, GpuSampler terrainSampler) {
        renderPipeline.renderFrame(pass, viewport, fogParameters, matrices, x, y, z, terrainSampler);

        int evicted = 0;
        while (sectionManager.terrainAreana.getUsedMB() > (max_geometry_memory - 100)) {
            if (!renderPipeline.removeARegion()) {
                break;
            }
            evicted++;
        }
        if (evicted > 0)
            Nvidium.dropped(evicted, evicted + " regions evicted, terrain memory over " + (max_geometry_memory - 100) + " MB");

        if (Nvidium.SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER && (System.currentTimeMillis() - last_sample_time) > 60000) {
            last_sample_time = System.currentTimeMillis();
            update_allowed_memory();
        }
    }

    //? if >= 26.3 {
    public void renderTranslucent(TerrainRenderPass pass, FrontendRenderPass renderPass, GpuSampler terrainSampler, OitStage stage) {
        this.renderPipeline.renderTranslucent(pass, renderPass, terrainSampler, stage);
    }
    //?} else {
    /*public void renderTranslucent(TerrainRenderPass pass, GpuSampler terrainSampler) {
        this.renderPipeline.renderTranslucent(pass, terrainSampler);
    }
    *///?}

    public void deleteSection(RenderSection section) {
        this.sectionManager.deleteSection(section);
    }

    public void uploadBuildResult(BuilderTaskOutput buildOutput) {
        if (buildOutput instanceof ChunkBuildOutput chunkBuildOutput) {
            this.sectionManager.uploadChunkBuildResult(chunkBuildOutput);
        }
        boolean newIndexData = buildOutput instanceof ChunkSortOutput o && SodiumResultCompatibility.containsNewIndexData(o);
        if (buildOutput instanceof ChunkSortOutput chunkSortOutput && newIndexData &&
                Nvidium.config.translucency_sorting_level == TranslucencySortingLevel.SODIUM) {
            this.sectionManager.uploadChunkSort(chunkSortOutput);
        }
    }

    public void addDebugInfo(ArrayList<String> debugInfo) {
        debugInfo.add("Mesh terrain: OpenGL GL_NV_mesh_shader " + Nvidium.MOD_VERSION + ", occlusion " + Nvidium.config.mesh_occlusion);
        debugInfo.add("Mem" + (Nvidium.SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER?"":" (fallback)") + ": " +
                (Nvidium.SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER?
                        this.sectionManager.terrainAreana.getAllocatedMB() :
                        this.sectionManager.terrainAreana.getUsedMB())
                + "/"+ this.max_geometry_memory + String.format(", F: %.2f", sectionManager.terrainAreana.getFragmentation()*100));
        debugInfo.add("Regions: " + sectionManager.getRegionManager().regionCount() + "/" + sectionManager.getRegionManager().maxRegions());
        this.renderPipeline.addDebugInfo(debugInfo);
    }

    private void update_allowed_memory() {
        if (Nvidium.config.automatic_memory) {
            max_geometry_memory = (glGetInteger(GL_GPU_MEMORY_INFO_CURRENT_AVAILABLE_VIDMEM_NVX) / 1024) + (sectionManager==null?0:sectionManager.terrainAreana.getMemoryUsed()/(1024*1024));
            max_geometry_memory -= 1024;
            max_geometry_memory = Math.max(2048, max_geometry_memory);
        } else {
            max_geometry_memory = Nvidium.config.max_geometry_memory;
        }
    }

    public SectionManager getSectionManager() {
        return sectionManager;
    }

    public void setTransformation(int id, Matrix4fc transform) {
        this.renderPipeline.setTransformation(id, transform);
    }

    public void setOrigin(int id, int x, int y, int z) {
        this.renderPipeline.setOrigin(id, x, y, z);
    }

    public int getMaxGeometryMemory() {
        return (int) max_geometry_memory;
    }
}
