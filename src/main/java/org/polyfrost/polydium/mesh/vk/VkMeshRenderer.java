/*
 * Vulkan counterpart of src/main/java/me/cortex/nvidium/RenderPipeline.java and NvidiumWorldRenderer.java from Nvidium
 * (https://github.com/MCRcortex/nvidium), branch 26.3: region frustum list, scene data and texture-shrink math copied.
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.vk;

//? if >= 1.21.11 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//? if >= 26.2 {
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanConst;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import org.joml.Vector4fc;
import org.polyfrost.polydium.mesh.mixin.gl.FrontendCommandEncoderAccessor;
import org.polyfrost.polydium.mesh.mixin.gl.FrontendRenderPassAccessor;
import java.util.Optional;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanConst;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanGpuSampler;
import org.polyfrost.polydium.vulkan.VulkanGpuTexture;
import org.polyfrost.polydium.vulkan.VulkanGpuTextureView;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;
import org.polyfrost.polydium.vulkan.VulkanRenderPipeline;
import java.util.OptionalDouble;
import java.util.OptionalInt;
*///?}
import it.unimi.dsi.fastutil.ints.IntArrayList;
//? if >= 26.2 {
import net.caffeinemc.mods.sodium.client.gpu.GPULimits;
//?} else
/*import net.caffeinemc.mods.sodium.client.gl.device.RenderDevice;*/
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.BuilderTaskOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.data.BuiltSectionMeshParts;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.impl.CompactChunkVertex;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Minecraft;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.EXTMeshShader;
import org.lwjgl.vulkan.KHRPushDescriptor;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkWriteDescriptorSet;
import org.polyfrost.polydium.client.perf.VulkanDynamicState;
import org.polyfrost.polydium.mesh.MeshWorldRenderer;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.SodiumSectionMask;
import org.polyfrost.polydium.mesh.buffers.IDeviceMappedBuffer;
import org.polyfrost.polydium.mesh.config.MeshOcclusion;
import org.polyfrost.polydium.mesh.managers.RegionManager;
import org.polyfrost.polydium.mesh.managers.SectionManager;
import org.polyfrost.polydium.mesh.mixin.minecraft.TextureAtlasAccessor;
import org.polyfrost.polydium.mesh.mixin.vk.VulkanEncoderMeshAccessor;
import org.polyfrost.polydium.mesh.mixin.vk.VulkanRenderPassMeshAccessor;
import org.polyfrost.polydium.mesh.sodiumCompat.SodiumResultCompatibility;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

public final class VkMeshRenderer implements MeshWorldRenderer {
    private static final int SCENE_BYTES = 128;
    private static final int COMMAND_BYTES = 16;
    private static final int SECTION_VISIBILITY_BYTES = 256 * 4;
    private static final long EVICT_MARGIN = 100L << 20;
    private static final long VRAM_RESERVE = 1024L << 20;
    private static final long BUDGET_SAMPLE_MS = 60_000L;
    private static final int MAX_TERRAIN_BUFFERS = 26;

    private final VkMeshDevice device = new VkMeshDevice();
    private final VkUploadStream uploads = new VkUploadStream();
    private SectionManager sectionManager;
    private final VkMeshPipelines pipelines;
    private final VkMeshTimer timer;
    private final boolean box;
    private final long geometryBytes;
    private final boolean liveBudget;
    private long limitBytes;
    private long lastBudgetSample;
    private final int terrainBuffers;
    private int maxSlots;

    private VkMeshDevice.VkBuffer scene;
    private VkMeshDevice.VkBuffer regionIndices;
    private VkMeshDevice.VkBuffer visibility;
    private VkMeshDevice.VkBuffer sectionIndices;
    private VkMeshDevice.VkBuffer commands;
    private long sodiumMask;

    private final BitSet inFrustum = new BitSet();
    private final IntArrayList resetVisibility = new IntArrayList();
    private boolean visibilityCleared;
    private long[] order = new long[64];
    private short[] slotRegions = new short[0];
    private int drawSlots;
    private int drawCommands;
    private boolean broken;

    public VkMeshRenderer() {
        VulkanDevice vulkan = ((VulkanEncoderMeshAccessor) encoder()).polydium$meshDevice();

        String occlusion = System.getProperty("polydium.meshOcclusion");
        boolean wantBox = occlusion != null ? occlusion.equalsIgnoreCase("box") : Nvidium.config.mesh_occlusion == MeshOcclusion.BOX;
        this.box = wantBox && VkMeshSupport.boxOcclusion;
        int vertexSize = SodiumResultCompatibility.VULKAN_VERTEX_STRIDE;
        this.liveBudget = liveBudget();
        long budget = this.liveBudget ? VkMeshSupport.deviceLocalHeap / 4L * 3L : geometryBytes();
        long maxBuffer = maxBufferBytes();
        int maxBuffers = Math.max(1, Math.min(MAX_TERRAIN_BUFFERS, VkMeshSupport.maxPerStageStorageBuffers - 3));
        this.terrainBuffers = (int) Math.max(1L, Math.min(maxBuffers, Math.max(budget >> 26, (budget + maxBuffer - 1) / maxBuffer)));
        long bufferBytes = Math.min(maxBuffer, budget / this.terrainBuffers) & -(16L << 20);
        long quadsPerBuffer = bufferBytes / (4L * vertexSize);
        this.geometryBytes = bufferBytes * this.terrainBuffers;
        this.limitBytes = this.liveBudget ? Math.min(geometryBytes(), this.geometryBytes) : this.geometryBytes;
        Nvidium.SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER = false;
        Nvidium.lastDrawnSections = -1;
        this.pipelines = new VkMeshPipelines(vulkan.vkDevice(), this.box, VkMeshSupport.representativeTest, this.terrainBuffers, quadsPerBuffer);
        this.timer = VkMeshSupport.timestampBits > 0 ? new VkMeshTimer(vulkan.vkDevice()) : null;

        try {
            this.sectionManager = new SectionManager(this.device, this.terrainBuffers, bufferBytes, this.uploads, vertexSize, this);
            RegionManager regions = this.sectionManager.getRegionManager();
            this.maxSlots = Math.min(regions.maxRegions(), VkMeshSupport.maxDrawIndirectCount);

            this.scene = VkMeshDevice.create("Polydium mesh scene", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, SCENE_BYTES);
            this.regionIndices = this.device.createDeviceOnlyMappedBuffer(this.maxSlots * 4L);
            if (this.box)
                this.visibility = this.device.createDeviceOnlyMappedBuffer((long) regions.maxRegions() * SECTION_VISIBILITY_BYTES);
            else
                this.sodiumMask = MemoryUtil.nmemAlloc((long) this.maxSlots * SodiumSectionMask.MASK_BYTES);
            this.sectionIndices = this.device.createDeviceOnlyMappedBuffer(this.maxSlots * 256L * 4L);
            this.commands = VkMeshDevice.create("Polydium mesh commands", VkMeshDevice.USAGE_INDIRECT | VkMeshDevice.USAGE_STORAGE | GpuBuffer.USAGE_COPY_DST, (long) this.maxSlots * COMMAND_BYTES);
        } catch (Throwable throwable) {
            this.delete();
            throw throwable;
        }
        this.sampleBudget();
        long[] vram = VkMeshSupport.memoryBudgetMB();
        Nvidium.LOGGER.info("Vulkan mesh terrain started: up to {} MB terrain (limit {} MB, {}) in {} x {} MB buffers (device-local heap {} MB, max allocation {} MB, max storage range {} MB, VRAM used/budget {}), {} occlusion, {}, GPU timestamps {}",
            this.geometryBytes >> 20, this.limitBytes >> 20, this.liveBudget ? "live VRAM budget" : "fixed", this.terrainBuffers, bufferBytes >> 20, VkMeshSupport.deviceLocalHeap >> 20, maxAllocationBytes() >> 20, VkMeshSupport.maxStorageRange >> 20,
            vram == null ? "unknown" : vram[0] + "/" + vram[1] + " MB", this.box ? "BOX" : "SODIUM", VkMeshSupport.meshConfig, this.timer != null ? "on" : "off");
    }

    private static long geometryBytes() {
        long limit;
        long heap = VkMeshSupport.deviceLocalHeap;
        int override = Integer.getInteger("polydium.meshTerrainMB", 0);
        if (override > 0) {
            limit = (long) override << 20;
        } else if (Nvidium.config.automatic_memory) {
            limit = heap <= 0L ? 1024L << 20 : VkMeshSupport.integrated ? Math.min(heap / 4L, 4L << 30) : heap >= 8L << 30 ? heap / 2L : heap / 3L;
        } else {
            limit = (long) Nvidium.config.max_geometry_memory << 20;
        }
        return Math.max(limit, 256L << 20);
    }

    private static boolean liveBudget() {
        return Integer.getInteger("polydium.meshTerrainMB", 0) <= 0 && Nvidium.config.automatic_memory && !VkMeshSupport.integrated
            && VkMeshSupport.deviceLocalHeap > 0L && VkMeshSupport.memoryBudgetMB() != null;
    }

    private void sampleBudget() {
        if (!this.liveBudget)
            return;
        this.lastBudgetSample = System.currentTimeMillis();
        long[] vram = VkMeshSupport.memoryBudgetMB();
        if (vram == null)
            return;
        long free = Math.max(0L, vram[1] - vram[0]) << 20;
        long allocated = this.sectionManager == null ? 0L : this.sectionManager.terrainAreana.getMemoryUsed();
        this.limitBytes = Math.min(this.geometryBytes, Math.max(Math.max(allocated, Math.min(2048L << 20, geometryBytes())), allocated + free - VRAM_RESERVE));
    }

    private static long maxBufferBytes() {
        long limit = maxAllocationBytes();
        if (VkMeshSupport.maxStorageRange > 0L)
            limit = Math.min(limit, VkMeshSupport.maxStorageRange);
        return Math.max(limit & -(64L << 20), 64L << 20);
    }

    private static long maxAllocationBytes() {
        //? if >= 26.2 {
        return RenderSystem.getDevice().getDeviceInfo().limits().maxMemoryAllocationSize();
        //?} else
        /*return VulkanDevice.active.getDeviceInfo().limits().maxMemoryAllocationSize();*/
    }

    private static VulkanCommandEncoder encoder() {
        //? if >= 26.2 {
        return (VulkanCommandEncoder) ((FrontendCommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder()).nvidium$getBackend();
        //?} else
        /*return VulkanDevice.active.createCommandEncoder();*/
    }

    public void prepare(Viewport viewport, ChunkRenderMatrices matrices, double x, double y, double z) {
        this.drawSlots = 0;
        this.drawCommands = 0;
        if (this.broken || viewport == null)
            return;
        Nvidium.terrainUsedMB = this.sectionManager.terrainAreana.getUsedMB();

        VulkanCommandEncoder encoder = encoder();
        VulkanEncoderMeshAccessor access = (VulkanEncoderMeshAccessor) encoder;
        if (access.polydium$meshCurrentRenderPass() != null) {
            this.fail("prepare", new IllegalStateException("a render pass is open in prepareChunkRendering"));
            return;
        }

        try {
            int slots = this.listRegions(viewport, x, y, z);
            this.writeScene(matrices, x, y, z, slots);
            if (slots > 0) {
                long indices = this.uploads.upload(this.regionIndices, 0L, slots * 4L);
                for (int slot = 0; slot < slots; slot++)
                    MemoryUtil.memPutInt(indices + slot * 4L, this.slotRegions[slot] & 0xFFFF);
                if (!this.box) {
                    SodiumSectionMask.fill(this.sectionManager.getRegionManager(), this.sodiumMask, this.slotRegions, slots);
                    this.drawCommands = this.writeDrawLists(slots);
                }
            }
            this.sectionManager.commitChanges();

            VkCommandBuffer commandBuffer = access.polydium$meshCommandBuffer();
            if (this.timer != null)
                this.timer.beginFrame(commandBuffer);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VulkanCommandEncoder.memoryBarrier(commandBuffer, stack);
                if (this.box) {
                    if (!this.visibilityCleared) {
                        VK10.vkCmdFillBuffer(commandBuffer, this.visibility.vk(), 0L, VK10.VK_WHOLE_SIZE, 1);
                        this.visibilityCleared = true;
                    }
                    for (int i = 0; i < this.resetVisibility.size(); i++)
                        VK10.vkCmdFillBuffer(commandBuffer, this.visibility.vk(), (long) this.resetVisibility.getInt(i) * SECTION_VISIBILITY_BYTES, SECTION_VISIBILITY_BYTES, 1);
                }
                this.resetVisibility.clear();
                this.uploads.flush(commandBuffer, encoder.transientMemory());
                VulkanCommandEncoder.memoryBarrier(commandBuffer, stack);

                if (slots > 0 && this.box) {
                    VK10.vkCmdBindPipeline(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_COMPUTE, this.pipelines.compact);
                    VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(5, stack);
                    storage(writes.get(0), stack, 0, this.regionIndices.vk());
                    storage(writes.get(1), stack, 1, VkMeshDevice.vk(this.sectionManager.getRegionManager().getSectionBuffer()));
                    storage(writes.get(2), stack, 2, this.visibility.vk());
                    storage(writes.get(3), stack, 3, this.sectionIndices.vk());
                    storage(writes.get(4), stack, 4, this.commands.vk());
                    KHRPushDescriptor.vkCmdPushDescriptorSetKHR(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_COMPUTE, this.pipelines.compactLayout.pipelineLayout(), 0, writes);
                    VK10.vkCmdDispatch(commandBuffer, slots, 1, 1);
                    VulkanCommandEncoder.memoryBarrier(commandBuffer, stack);
                }
                if (this.timer != null)
                    this.timer.endCompact(commandBuffer);
            }
            this.drawSlots = slots;
            if (this.box)
                this.drawCommands = slots;

            if (System.currentTimeMillis() - this.lastBudgetSample >= BUDGET_SAMPLE_MS)
                this.sampleBudget();
            int maxUsedMB = (int) ((this.limitBytes - EVICT_MARGIN) >> 20);
            int evicted = 0;
            while (this.sectionManager.terrainAreana.getUsedMB() > maxUsedMB && this.evictFarthest(x, y, z))
                evicted++;
            if (evicted > 0)
                Nvidium.dropped(evicted, evicted + " regions evicted, terrain memory over " + maxUsedMB + " MB");
        } catch (Throwable throwable) {
            this.fail("prepare", throwable);
        }
    }

    private int writeDrawLists(int slots) {
        int taskSections = VkMeshSupport.taskSections;
        int draws = 0;
        long entries = 0L;
        for (int slot = 0; slot < slots; slot++) {
            int visible = this.maskBits(slot);
            if (visible > 0) {
                draws++;
                entries += (visible + taskSections - 1) / taskSections * taskSections;
            }
        }
        if (draws == 0)
            return 0;

        long command = this.uploads.upload(this.commands, 0L, (long) draws * COMMAND_BYTES);
        long index = this.uploads.upload(this.sectionIndices, 0L, entries * 4L);
        int cursor = 0;
        for (int slot = 0; slot < slots; slot++) {
            int visible = this.maskBits(slot);
            if (visible == 0)
                continue;
            int first = cursor;
            int region = (this.slotRegions[slot] & 0xFFFF) << 8;
            long mask = this.sodiumMask + (long) slot * SodiumSectionMask.MASK_BYTES;
            for (int word = 0; word < 4; word++) {
                long bits = MemoryUtil.memGetLong(mask + word * 8L);
                while (bits != 0L) {
                    MemoryUtil.memPutInt(index + cursor++ * 4L, region | word << 6 | Long.numberOfTrailingZeros(bits));
                    bits &= bits - 1L;
                }
            }
            int groups = (visible + taskSections - 1) / taskSections;
            while (cursor < first + groups * taskSections)
                MemoryUtil.memPutInt(index + cursor++ * 4L, -1);
            MemoryUtil.memPutInt(command, groups);
            MemoryUtil.memPutInt(command + 4L, 1);
            MemoryUtil.memPutInt(command + 8L, 1);
            MemoryUtil.memPutInt(command + 12L, first);
            command += COMMAND_BYTES;
        }
        return draws;
    }

    private int maskBits(int slot) {
        long mask = this.sodiumMask + (long) slot * SodiumSectionMask.MASK_BYTES;
        return Long.bitCount(MemoryUtil.memGetLong(mask)) + Long.bitCount(MemoryUtil.memGetLong(mask + 8L))
            + Long.bitCount(MemoryUtil.memGetLong(mask + 16L)) + Long.bitCount(MemoryUtil.memGetLong(mask + 24L));
    }

    private int listRegions(Viewport viewport, double x, double y, double z) {
        RegionManager regions = this.sectionManager.getRegionManager();
        int chunkX = (int) Math.floor(x) >> 4;
        int chunkY = (int) Math.floor(y) >> 4;
        int chunkZ = (int) Math.floor(z) >> 4;
        int keep = Nvidium.config.region_keep_distance;
        boolean trimFar = keep != 257 && keep != 32 && keep > Minecraft.getInstance().options.getEffectiveRenderDistance();

        int visible = 0;
        for (int i = 0; i < regions.maxRegionIndex(); i++) {
            if (regions.regionExists(i) && trimFar && !regions.withinSquare(keep + 4, i, chunkX, chunkY, chunkZ))
                this.sectionManager.removeRegionById(i);

            if (regions.regionExists(i) && regions.isRegionVisible(viewport, i)) {
                if (visible == this.order.length)
                    this.order = Arrays.copyOf(this.order, visible * 2);
                this.order[visible++] = (long) regions.distance(i, chunkX, chunkY, chunkZ) << 32 | i;
                this.inFrustum.set(i);
            } else if (this.inFrustum.get(i)) {
                this.inFrustum.clear(i);
                this.resetVisibility.add(i);
            }
        }

        Arrays.sort(this.order, 0, visible);
        int slots = Math.min(visible, this.maxSlots);
        if (this.slotRegions.length < slots)
            this.slotRegions = new short[Math.max(slots, this.slotRegions.length * 2)];
        for (int slot = 0; slot < slots; slot++)
            this.slotRegions[slot] = (short) this.order[slot];
        return slots;
    }

    private void writeScene(ChunkRenderMatrices matrices, double x, double y, double z, int slots) {
        int chunkX = (int) Math.floor(x) >> 4;
        int chunkY = (int) Math.floor(y) >> 4;
        int chunkZ = (int) Math.floor(z) >> 4;
        float deltaX = (float) (x - (chunkX << 4));
        float deltaY = (float) (y - (chunkY << 4));
        float deltaZ = (float) (z - (chunkZ << 4));

        TextureAtlasAccessor atlas = (TextureAtlasAccessor) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
        //? if >= 26.2 {
        double subTexelPrecision = 1 << GPULimits.getSubTexelPrecisionBits();
        //?} else
        /*double subTexelPrecision = 1 << RenderDevice.INSTANCE.getSubTexelPrecisionBits();*/
        double subTexelOffset = 1.0F / CompactChunkVertex.TEXTURE_MAX_VALUE;

        long address = this.uploads.upload(this.scene, 0L, SCENE_BYTES);
        Matrix4f viewProjection = new Matrix4f(matrices.projection()).mul(matrices.modelView()).translate(-deltaX, -deltaY, -deltaZ);
        //? if < 26.1
        /*viewProjection = new Matrix4f().translate(0.0F, 0.0F, 0.5F).scale(1.0F, 1.0F, 0.5F).mul(viewProjection);*/
        viewProjection.getToAddress(address);
        MemoryUtil.memPutInt(address + 64, chunkX);
        MemoryUtil.memPutInt(address + 68, chunkY);
        MemoryUtil.memPutInt(address + 72, chunkZ);
        MemoryUtil.memPutInt(address + 76, 0);
        MemoryUtil.memPutFloat(address + 80, -deltaX);
        MemoryUtil.memPutFloat(address + 84, -deltaY);
        MemoryUtil.memPutFloat(address + 88, -deltaZ);
        MemoryUtil.memPutFloat(address + 92, 0.0F);
        //? if >= 26.2 {
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        //?} else
        /*RenderTarget target = Minecraft.getInstance().getMainRenderTarget();*/
        MemoryUtil.memPutFloat(address + 96, target.width / 2.0F);
        MemoryUtil.memPutFloat(address + 100, target.height / 2.0F);
        MemoryUtil.memPutFloat(address + 104, (float) (subTexelOffset - ((1.0D / atlas.nvidium$getWidth()) / subTexelPrecision)));
        MemoryUtil.memPutFloat(address + 108, (float) (subTexelOffset - ((1.0D / atlas.nvidium$getHeight()) / subTexelPrecision)));
        MemoryUtil.memPutFloat(address + 112, 1.0F / atlas.nvidium$getWidth());
        MemoryUtil.memPutFloat(address + 116, 1.0F / atlas.nvidium$getHeight());
        MemoryUtil.memPutInt(address + 120, Minecraft.getInstance().options.textureFiltering().get() == TextureFilteringMethod.RGSS ? 2 : 0);
        MemoryUtil.memPutInt(address + 124, slots);
    }

    private boolean evictFarthest(double x, double y, double z) {
        RegionManager regions = this.sectionManager.getRegionManager();
        int chunkX = (int) Math.floor(x) >> 4;
        int chunkY = (int) Math.floor(y) >> 4;
        int chunkZ = (int) Math.floor(z) >> 4;
        int farthest = -1;
        int farthestDistance = -1;
        for (int i = 0; i < regions.maxRegionIndex(); i++) {
            if (!regions.regionExists(i))
                continue;
            int distance = regions.distance(i, chunkX, chunkY, chunkZ);
            if (distance > farthestDistance) {
                farthestDistance = distance;
                farthest = i;
            }
        }
        if (farthest < 0)
            return false;
        this.sectionManager.removeRegionById(farthest);
        return true;
    }

    //? if >= 26.2 {
    /** Draws solid and cutout terrain into the open pass (26.3: FrontendRenderPass, 26.2: RenderPass); the SOLID renderLayer call. */
    public void draw(FrontendRenderPassAccessor frontend, TerrainRenderPass pass, FogParameters fog, GpuSampler terrainSampler) {
        this.draw((VulkanRenderPass) frontend.polydium$meshBackend(), colorFormats(frontend.polydium$meshColorAttachments()), pass, fog, terrainSampler);
    }

    private static int[] colorFormats(List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> attachments) {
        int[] formats = new int[attachments.size()];
        for (int i = 0; i < formats.length; i++) {
            RenderPassDescriptor.Attachment<Optional<Vector4fc>> attachment = attachments.get(i);
            formats[i] = attachment == null ? VK10.VK_FORMAT_UNDEFINED : VulkanConst.toVk(attachment.textureView().texture().getFormat());
        }
        return formats;
    }
    //?} else {
    /*
    public static boolean renderLayer(MeshWorldRenderer renderer, Viewport viewport, TerrainRenderPass pass, ChunkRenderMatrices matrices,
                                      double x, double y, double z, FogParameters fog, GpuSampler terrainSampler) {
        if (pass == DefaultTerrainRenderPasses.TRANSLUCENT)
            return false;
        if (pass == DefaultTerrainRenderPasses.SOLID && renderer instanceof VkMeshRenderer mesh) {
            SodiumSectionMask.cull(matrices, x, y, z);
            mesh.prepare(viewport, matrices, x, y, z);
            RenderTarget target = pass.getTarget();
            VulkanRenderPass backend = (VulkanRenderPass) encoder().createRenderPass(() -> "Polydium mesh terrain",
                target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty());
            try {
                mesh.draw(backend, new int[]{VulkanConst.toVk(((VulkanGpuTexture) target.getColorTexture()).gpuFormat())}, pass, fog, terrainSampler);
            } finally {
                backend.close();
            }
        }
        return true;
    }
    *///?}

    private void draw(VulkanRenderPass backend, int[] colorFormats, TerrainRenderPass pass, FogParameters fog, GpuSampler terrainSampler) {
        if (this.broken || this.drawSlots == 0)
            return;

        try {
            VulkanRenderPassMeshAccessor access = (VulkanRenderPassMeshAccessor) backend;
            if (!access.polydium$meshHasDepth())
                return;

            VkCommandBuffer commandBuffer = access.polydium$meshCommandBuffer();
            VkMeshPipelines.Graphics graphics = this.pipelines.graphics(colorFormats);
            RegionManager regions = this.sectionManager.getRegionManager();
            //? if >= 26.1 {
            GpuTextureView light = Minecraft.getInstance().gameRenderer.lightmap();
            //?} else
            /*GpuTextureView light = Minecraft.getInstance().gameRenderer.lightTexture().getTextureView();*/

            boolean timed = this.timer != null && this.timer.beginDraw(commandBuffer);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VK10.vkCmdBindPipeline(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, graphics.terrain());
                VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(7, stack);
                uniform(writes.get(0), stack, 0, this.scene.vk());
                storage(writes.get(1), stack, 1, VkMeshDevice.vk(regions.getSectionBuffer()));
                storage(writes.get(2), stack, 2, this.sectionIndices.vk());
                IDeviceMappedBuffer[] terrain = this.sectionManager.terrainAreana.buffers;
                VkDescriptorBufferInfo.Buffer terrainInfo = VkDescriptorBufferInfo.calloc(terrain.length, stack);
                for (int i = 0; i < terrain.length; i++)
                    terrainInfo.get(i).buffer(VkMeshDevice.vk(terrain[terrain[i] != null ? i : 0])).offset(0L).range(VK10.VK_WHOLE_SIZE);
                writes.get(3).sType$Default().dstBinding(3).descriptorType(VkMeshPipelines.STORAGE).descriptorCount(terrain.length).pBufferInfo(terrainInfo);
                image(writes.get(4), stack, 4, pass.getAtlas(), terrainSampler);
                image(writes.get(5), stack, 5, light, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                storage(writes.get(6), stack, 6, this.commands.vk());
                KHRPushDescriptor.vkCmdPushDescriptorSetKHR(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, this.pipelines.terrainLayout.pipelineLayout(), 0, writes);

                ByteBuffer constants = stack.malloc(VkMeshPipelines.FOG_CONSTANTS);
                constants.putFloat(fog.red()).putFloat(fog.green()).putFloat(fog.blue()).putFloat(fog.alpha());
                constants.putFloat(fog.environmentalStart()).putFloat(fog.environmentalEnd()).putFloat(fog.renderStart()).putFloat(fog.renderEnd()).flip();
                VK10.vkCmdPushConstants(commandBuffer, this.pipelines.terrainLayout.pipelineLayout(), VK10.VK_SHADER_STAGE_FRAGMENT_BIT, 0, constants);
                if (this.drawCommands > 0)
                    EXTMeshShader.vkCmdDrawMeshTasksIndirectEXT(commandBuffer, this.commands.vk(), 0L, this.drawCommands, COMMAND_BYTES);

                if (this.box) {
                    VK10.vkCmdBindPipeline(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, graphics.raster());
                    VkWriteDescriptorSet.Buffer raster = VkWriteDescriptorSet.calloc(5, stack);
                    uniform(raster.get(0), stack, 0, this.scene.vk());
                    storage(raster.get(1), stack, 1, VkMeshDevice.vk(regions.getRegionBuffer()));
                    storage(raster.get(2), stack, 2, VkMeshDevice.vk(regions.getSectionBuffer()));
                    storage(raster.get(3), stack, 3, this.regionIndices.vk());
                    storage(raster.get(4), stack, 4, this.visibility.vk());
                    KHRPushDescriptor.vkCmdPushDescriptorSetKHR(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, this.pipelines.rasterLayout.pipelineLayout(), 0, raster);
                    EXTMeshShader.vkCmdDrawMeshTasksEXT(commandBuffer, this.drawSlots, 1, 1);
                }
                if (timed)
                    this.timer.endDraw(commandBuffer);
            } finally {
                VulkanRenderPipeline pipeline = access.polydium$meshPipeline();
                if (pipeline != null)
                    VK10.vkCmdBindPipeline(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline.withDepthPipeline());
                access.polydium$meshSetDescriptorDirty(true);
                VulkanDynamicState.reset();
            }
        } catch (Throwable throwable) {
            this.fail("draw", throwable);
        }
    }

    private static void storage(VkWriteDescriptorSet write, MemoryStack stack, int binding, long buffer) {
        write.sType$Default().dstBinding(binding).descriptorType(VkMeshPipelines.STORAGE).descriptorCount(1)
            .pBufferInfo(VkDescriptorBufferInfo.calloc(1, stack).buffer(buffer).offset(0L).range(VK10.VK_WHOLE_SIZE));
    }

    private static void uniform(VkWriteDescriptorSet write, MemoryStack stack, int binding, long buffer) {
        write.sType$Default().dstBinding(binding).descriptorType(VkMeshPipelines.UNIFORM).descriptorCount(1)
            .pBufferInfo(VkDescriptorBufferInfo.calloc(1, stack).buffer(buffer).offset(0L).range(SCENE_BYTES));
    }

    private static void image(VkWriteDescriptorSet write, MemoryStack stack, int binding, GpuTextureView view, GpuSampler sampler) {
        write.sType$Default().dstBinding(binding).descriptorType(VkMeshPipelines.SAMPLER).descriptorCount(1)
            .pImageInfo(VkDescriptorImageInfo.calloc(1, stack).sampler(((VulkanGpuSampler) sampler).vkSampler())
                .imageView(((VulkanGpuTextureView) view).vkImageView()).imageLayout(VK10.VK_IMAGE_LAYOUT_GENERAL));
    }

    private void fail(String stage, Throwable throwable) {
        if (this.broken)
            return;
        this.broken = true;
        this.drawSlots = 0;
        this.drawCommands = 0;
        this.uploads.release();
        Nvidium.FORCE_DISABLE = true;
        Nvidium.MESH_UNSUPPORTED_REASON = "failed: " + throwable;
        Nvidium.LOGGER.error("Vulkan mesh terrain {} failed; Sodium draws terrain after a reload", stage, throwable);
        Minecraft minecraft = Minecraft.getInstance();
        //? if >= 26.2 {
        minecraft.schedule(minecraft.levelExtractor::allChanged);
        //?} else
        /*minecraft.schedule(minecraft.levelRenderer::allChanged);*/
    }

    @Override
    public void uploadBuildResult(BuilderTaskOutput buildOutput) {
        if (!this.broken && buildOutput instanceof ChunkBuildOutput build) {
            this.sectionManager.uploadChunkBuildResult(build);
            for (TerrainRenderPass pass : List.of(DefaultTerrainRenderPasses.SOLID, DefaultTerrainRenderPasses.CUTOUT)) {
                BuiltSectionMeshParts parts = build.meshes.remove(pass);
                if (parts != null)
                    parts.getVertexData().free();
            }
        }
    }

    @Override
    public void enqueueRegionSort(int regionId) {
    }

    @Override
    public void deleteSection(RenderSection section) {
        this.sectionManager.deleteSection(section);
    }

    @Override
    public void addDebugInfo(ArrayList<String> debugInfo) {
        debugInfo.add("Mesh terrain: Vulkan VK_EXT_mesh_shader " + Nvidium.MOD_VERSION + ", occlusion " + (this.box ? "BOX" : "SODIUM")
            + (Nvidium.LOCAL_READ ? ", local read" : "") + (this.broken ? ", FAILED" : ""));
        debugInfo.add("Mem: " + this.sectionManager.terrainAreana.getUsedMB() + "/" + this.sectionManager.terrainAreana.getAllocatedMB() + "/" + (this.limitBytes >> 20) + "/" + (this.geometryBytes >> 20) + " in " + this.terrainBuffers
            + String.format(", F: %.2f", this.sectionManager.terrainAreana.getFragmentation() * 100));
        if (Nvidium.gpuFrames > 0L)
            debugInfo.add(String.format("GPU: compact %.3f ms, draw %.3f ms (avg)", Nvidium.gpuCompactNanos / 1e6 / Nvidium.gpuFrames, Nvidium.gpuDrawNanos / 1e6 / Nvidium.gpuFrames));
        debugInfo.add("Regions: " + this.sectionManager.getRegionManager().regionCount() + "/" + this.sectionManager.getRegionManager().maxRegions()
            + ", drawn " + this.drawSlots + (Nvidium.lastDrawnSections >= 0 ? ", sections " + Nvidium.lastDrawnSections : ""));
    }

    @Override
    public SectionManager getSectionManager() {
        return this.sectionManager;
    }

    @Override
    public int getMaxGeometryMemory() {
        return (int) (this.limitBytes >> 20);
    }

    @Override
    public void delete() {
        for (VkMeshDevice.VkBuffer buffer : new VkMeshDevice.VkBuffer[]{this.scene, this.regionIndices, this.visibility, this.sectionIndices, this.commands}) {
            if (buffer != null)
                buffer.delete();
        }
        if (this.sectionManager != null)
            this.sectionManager.destroy();
        if (this.sodiumMask != 0L) {
            MemoryUtil.nmemFree(this.sodiumMask);
            this.sodiumMask = 0L;
        }
        this.uploads.delete();
        VkMeshPipelines pipelines = this.pipelines;
        VkMeshTimer timer = this.timer;
        encoder().queueForDestroy(() -> {
            pipelines.destroy();
            if (timer != null)
                timer.destroy();
        });
    }
}
//?}
