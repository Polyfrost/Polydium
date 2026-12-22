package org.polyfrost.polydium.vulkan.sodium

import org.polyfrost.polydium.client.perf.uncheckedCast

import com.mojang.renderpearl.api.textures.GpuTextureView
import org.polyfrost.polydium.client.perf.IrisShaders
import org.polyfrost.polydium.vulkan.ShineVulkan
import org.polyfrost.polydium.vulkan.VulkanActive
import org.polyfrost.polydium.vulkan.VulkanConst
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.systems.RenderPassBackend
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.blaze3d.textures.TextureFormat
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
import com.mojang.blaze3d.buffers.Std140Builder
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap
import net.caffeinemc.mods.sodium.client.SodiumClientMod
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBuffer
import net.caffeinemc.mods.sodium.client.gl.device.CommandList
import net.caffeinemc.mods.sodium.client.gl.device.RenderDevice
import net.caffeinemc.mods.sodium.client.gl.device.MultiDrawBatch
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices
import net.caffeinemc.mods.sodium.client.render.chunk.SharedQuadIndexBuffer
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderListIterable
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.impl.CompactChunkVertex
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform
import net.caffeinemc.mods.sodium.client.util.FogParameters
import net.caffeinemc.mods.sodium.client.util.UInt32
import net.caffeinemc.mods.sodium.mixin.core.render.texture.TextureAtlasAccessor
import net.minecraft.client.Minecraft
import net.minecraft.client.TextureFilteringMethod
import net.minecraft.client.renderer.DynamicUniformStorage
import net.minecraft.client.renderer.MappableRingBuffer
import net.minecraft.client.renderer.texture.TextureAtlas
import net.minecraft.resources.Identifier
import org.joml.Matrix4f
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.Pointer
import org.lwjgl.vulkan.VkDrawIndexedIndirectCommand
import org.lwjgl.vulkan.VkMultiDrawIndexedInfoEXT
import org.polyfrost.polydium.client.perf.SodiumGlIndirect
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
import org.polyfrost.polydium.mixin.client.perf.sodium.vulkan.MixinVulkanChunkRendererInvoker
import org.polyfrost.polydium.vulkan.MoulberryVulkan
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanRenderPass
import org.polyfrost.polydium.vulkan.VulkanRenderPipeline
import org.polyfrost.polydium.vulkan.compat.DeviceInfo

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.nio.ByteBuffer
import java.util.OptionalDouble
import java.util.OptionalInt

object SodiumVulkan {
    @JvmField var sectionTimeInfo: GpuBuffer? = null

    private val SODIUM_08 = PolydiumMixinPlugin.SODIUM_V08
    private var globals08: DynamicUniformStorage<Globals>? = null
    private val PREPARE_CHUNK_DATA: MethodHandle?

    init {
        PREPARE_CHUNK_DATA = if (SODIUM_08) {
            try {
                MethodHandles.publicLookup().findVirtual(RenderRegion.DeviceResources::class.java, "prepareChunkData",
                    MethodType.methodType(GlBuffer::class.java, CommandList::class.java))
            } catch (e: ReflectiveOperationException) {
                throw IllegalStateException("Sodium 0.8.x without RenderRegion.DeviceResources.prepareChunkData", e)
            }
        } else null
    }

    @JvmField val VERTEX_FORMAT: VertexFormat = VertexFormat.builder()
        .add("a_Position", VulkanConst.vertexElement(VertexFormatElement.Type.UINT, 2))
        .add("a_Color", VertexFormatElement.COLOR)
        .add("a_TexCoord", VulkanConst.vertexElement(VertexFormatElement.Type.USHORT, 2))
        .add("a_LightAndData", VulkanConst.vertexElement(VertexFormatElement.Type.UBYTE, 4))
        .build()

    private val SHADER = Identifier.fromNamespaceAndPath("polydium", "sodium/block_layer_opaque")
    private val PIPELINES: MutableMap<TerrainRenderPass, RenderPipeline> = Reference2ReferenceOpenHashMap()

    private const val INDIRECT_INITIAL_SIZE = 512_000
    private const val USAGE_INDIRECT_PARAMETERS = 512
    private var indirectRing: MappableRingBuffer? = null
    private var indirectView: GpuBuffer.MappedView? = null
    private var indirectOffset = 0
    private var indirectSize = 0

    private var multiDrawScratch = 0L
    private var multiDrawScratchCapacity = 0

    @JvmStatic private fun pipeline(pass: TerrainRenderPass): RenderPipeline {
        return PIPELINES.computeIfAbsent(pass) { p ->
            val vanilla = p.pipeline
            val builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("sodium", vanilla.location.path))
                .withVertexShader(SHADER)
                .withFragmentShader(SHADER)
                .withSampler("u_LightTex")
                .withSampler("u_BlockTex")
                .withUniform("u_Globals", UniformType.UNIFORM_BUFFER)
                .withCull(vanilla.isCull)
                .withVertexFormat(VERTEX_FORMAT, VertexFormat.Mode.QUADS)
                .withShaderDefine("USE_VERTEX_COMPRESSION")
                .withShaderDefine("USE_FOG")
            if (SODIUM_08) {
                builder.withUniform("ChunkData", UniformType.UNIFORM_BUFFER).withShaderDefine("SODIUM_REGION_FADE")
            } else {
                builder.withUniform("u_SectionTimeInfo", UniformType.TEXEL_BUFFER, TextureFormat.RED8I)
            }
            VulkanRenderPipeline.withColor(builder, VulkanRenderPipeline.colorState(vanilla))
            VulkanRenderPipeline.withDepth(builder, VulkanRenderPipeline.depthState(vanilla))
            if (p.isTranslucent) {
                builder.withShaderDefine("ALPHA_CUTOUT", 0.01f)
            } else if (p.supportsFragmentDiscard()) {
                builder.withShaderDefine("ALPHA_CUTOUT", 0.5f)
            }
            if (SssVulkan.LOADED) {
                builder.withShaderDefine("SSS_SATURATION").withUniform(SssVulkan.UNIFORM, UniformType.UNIFORM_BUFFER)
            }
            if (!ShineVulkan.LOADED) {
                return@computeIfAbsent builder.build()
            }
            val pipeline = builder.withSampler("u_ShineMaskTex").withUniform("ShineTerrain", UniformType.UNIFORM_BUFFER).build()
            val scene = VulkanRenderPipeline.colorState(vanilla)
            VulkanActive.COLOR_TARGETS.put(pipeline, arrayOf(scene, scene, scene))
            pipeline
        }
    }

    @JvmStatic fun render(commandList: CommandList, renderLists: ChunkRenderListIterable, renderPass: TerrainRenderPass,
        camera: CameraTransform, indexedRenderingEnabled: Boolean, sharedIndexBuffer: SharedQuadIndexBuffer,
        terrainSampler: GpuSampler, uniformBuffer: GpuBufferSlice) {
        val useBlockFaceCulling = MoulberryVulkan.useBlockFaceCulling(SodiumClientMod.options().performance.useBlockFaceCulling)
        val useIndexedTessellation = renderPass.isTranslucent && indexedRenderingEnabled

        val iterator = renderLists.iterator(renderPass.isTranslucent)
        var hasDrawBatches = false

        while (iterator.hasNext()) {
            val renderList = iterator.next()

            val region = renderList.region
            val storage = region.getStorage(renderPass)

            if (storage == null) {
                continue
            }

            if (region.resources == null) {
                region.clearCachedBatchFor(renderPass)
                continue
            }

            val batch = region.getCachedBatch(renderPass)
            if (MoulberryVulkan.axiomChunksChanged()) batch.clear()
            if (!batch.isFilled) {
                MixinVulkanChunkRendererInvoker.`polydium$fillCommandBuffer`(batch, region, storage, renderList, camera, renderPass,
                    useBlockFaceCulling, useIndexedTessellation)
            }

            if (batch.isEmpty) {
                continue
            }

            hasDrawBatches = true

            if (!useIndexedTessellation) {
                //? if >= 26.1 {
                sharedIndexBuffer.ensureCapacity(commandList, if (SODIUM_08) maxElementCount(batch) else UInt32.downcast(batch.maxElementCount))
                //?} else {
                /*sharedIndexBuffer.ensureCapacity(commandList, maxElementCount(batch))
                *///?}
            }
            if (SODIUM_08) {
                chunkData(region.resources)
            }
        }

        if (hasDrawBatches) {
            draw(renderLists, renderPass, camera, useIndexedTessellation, sharedIndexBuffer, terrainSampler, uniformBuffer)
        }
    }

    @JvmStatic private fun maxElementCount(batch: MultiDrawBatch): Int {
        var elements = 0
        for (i in 0 until batch.size) {
            elements = Math.max(elements, MemoryUtil.memGetInt(batch.pElementCount + (i.toLong() shl 2)))
        }
        return elements
    }

    @JvmStatic private fun draw(renderLists: ChunkRenderListIterable, renderPass: TerrainRenderPass, camera: CameraTransform,
        useIndexedTessellation: Boolean, sharedIndexBuffer: SharedQuadIndexBuffer,
        terrainSampler: GpuSampler, uniformData: GpuBufferSlice) {
        val target = renderPass.target
        val device = VulkanDevice.current()
        val info = device.getDeviceInfo()
        // A shader pack wraps the pass below and draws without indirect commands
        var indirect = !IrisShaders.packInUse() && SodiumGlIndirect.allowsMultiDrawIndirect(info.features.multiDrawIndirect, info.features.nonZeroFirstInstance,
            info.vendorName)
        var multiDraw = !indirect && info.features.multiDrawDirectInterleaved

        if (indirect) {
            var commands = 0
            val counting = renderLists.iterator(renderPass.isTranslucent)
            while (counting.hasNext()) {
                val region = counting.next().region
                if (region.getStorage(renderPass) != null && region.resources != null) {
                    commands += region.getCachedBatch(renderPass).size
                }
            }
            reserveIndirect(commands * VkDrawIndexedIndirectCommand.SIZEOF)
        }

        val saturation = if (SssVulkan.LOADED) SssVulkan.slice() else null

        // A shader pack replaces the terrain shader and its targets, and only hooks the plain pass below
        val shine = ShineVulkan.LOADED && !IrisShaders.packInUse()
        if (shine) {
            ShineVulkan.beginPass()
            val regions = renderLists.iterator(renderPass.isTranslucent)
            while (regions.hasNext()) {
                val region = regions.next().region
                if (region.getStorage(renderPass) != null && region.resources != null && !region.getCachedBatch(renderPass).isEmpty) {
                    ShineVulkan.prepareRegion(region)
                }
            }
        }

        val pass = if (shine) ShineVulkan.createRenderPass(device, target)
        else device.createCommandEncoder().createRenderPass({ "Terrain" },
            target.colorTextureView.uncheckedCast<GpuTextureView>(), OptionalInt.empty(), target.depthTextureView, OptionalDouble.empty())
        val vk = pass as? VulkanRenderPass
        if (vk == null) {
            indirect = false
            multiDraw = false
        }
        try {
            val stack = MemoryStack.stackPush()
            try {
                pass.setPipeline(pipeline(renderPass))

                if (!useIndexedTessellation) {
                    pass.setIndexBuffer(gpu(sharedIndexBuffer.bufferObject), VertexFormat.IndexType.INT)
                }

                pass.setUniform("u_Globals", uniformData)
                if (saturation != null) {
                    pass.setUniform(SssVulkan.UNIFORM, saturation)
                }
                if (!SODIUM_08) {
                    pass.setUniform("u_SectionTimeInfo", sectionTimeInfo ?: throw IllegalStateException("Sodium has no section time buffer"))
                }
                //? if >= 26.1 {
                val lightmap = Minecraft.getInstance().gameRenderer.lightmap()
                //?} else {
                /*val lightmap = Minecraft.getInstance().gameRenderer.lightTexture().textureView
                *///?}
                pass.bindTexture("u_LightTex", lightmap, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
                pass.bindTexture("u_BlockTex", renderPass.atlas, terrainSampler)
                if (shine && vk != null) {
                    ShineVulkan.bindPass(vk, renderPass.atlas, terrainSampler)
                }

                // mapped by reserveIndirect above
                val ring = indirectRing
                val view = indirectView
                val pushConstants = stack.nmalloc(VulkanRenderPipeline.SODIUM_PUSH_CONSTANT_RANGE)
                val iterator = renderLists.iterator(renderPass.isTranslucent)

                while (iterator.hasNext()) {
                    val region = iterator.next().region

                    if (region.getStorage(renderPass) == null) {
                        continue
                    }

                    val resources = region.resources

                    if (resources == null) {
                        continue
                    }

                    val batch = region.getCachedBatch(renderPass)

                    if (batch.isEmpty) {
                        continue
                    }

                    if (useIndexedTessellation) {
                        pass.setIndexBuffer(gpu(resources.indexBuffer), VertexFormat.IndexType.INT)
                    }

                    pass.setVertexBuffer(0, gpu(resources.geometryBuffer))

                    MemoryUtil.memPutFloat(pushConstants, cameraTranslation(region.originX, camera.intX, camera.fracX))
                    MemoryUtil.memPutFloat(pushConstants + 4, cameraTranslation(region.originY, camera.intY, camera.fracY))
                    MemoryUtil.memPutFloat(pushConstants + 8, cameraTranslation(region.originZ, camera.intZ, camera.fracZ))
                    MemoryUtil.memPutInt(pushConstants + 12, Math.toIntExact(System.currentTimeMillis() - region.creationTime))
                    if (SODIUM_08) {
                        MemoryUtil.memPutInt(pushConstants + 16, 0)
                        pass.setUniform("ChunkData", gpu(chunkData(resources)))
                    } else {
                        //? if >= 26.1 {
                        MemoryUtil.memPutInt(pushConstants + 16, region.id)
                        //?}
                    }
                    pushConstants(pass, pushConstants, VulkanRenderPipeline.SODIUM_PUSH_CONSTANT_RANGE)
                    if (shine && vk != null) {
                        ShineVulkan.bindRegion(vk)
                    }

                    if (indirect && vk != null && ring != null && view != null) {
                        drawBatchIndirect(vk, ring, view, batch)
                    } else {
                        drawBatch(pass, batch, multiDraw)
                    }
                }
            } finally {
                stack.close()
            }
        } finally {
            pass.close()
            if (shine) {
                ShineVulkan.endPass()
            }
        }
    }

    @JvmStatic fun chunkData(resources: RenderRegion.DeviceResources): GlBuffer {
        try {
            return PREPARE_CHUNK_DATA.uncheckedCast<MethodHandle>().invoke(resources, VkCommandList.INSTANCE) as GlBuffer
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @Suppress("DEPRECATION") // the game still registers the block atlas under this constant
    @JvmStatic fun globals08(matrices: ChunkRenderMatrices, fog: FogParameters): GpuBufferSlice {
        var globals = globals08
        if (globals == null) {
            globals = DynamicUniformStorage("Sodium terrain uniforms", 256, 8)
            globals08 = globals
        }
        val subTexelPrecision = (1 shl RenderDevice.INSTANCE.subTexelPrecisionBits).toDouble()
        val subTexelOffset = (1.0f / CompactChunkVertex.TEXTURE_MAX_VALUE).toDouble()
        val atlas = Minecraft.getInstance().textureManager.getTexture(TextureAtlas.LOCATION_BLOCKS).uncheckedCast<TextureAtlasAccessor>()
        return globals.writeUniform(Globals(
            Matrix4f(matrices.projection()),
            Matrix4f(matrices.modelView()),
            fog.red(), fog.green(), fog.blue(), fog.alpha(),
            fog.environmentalStart(), fog.environmentalEnd(),
            fog.renderStart(), fog.renderEnd(),
            1.0f / atlas.`sodium$getWidth`(), 1.0f / atlas.`sodium$getHeight`(),
            (subTexelOffset - 1.0 / atlas.`sodium$getWidth`() / subTexelPrecision).toFloat(),
            (subTexelOffset - 1.0 / atlas.`sodium$getHeight`() / subTexelPrecision).toFloat(),
            (1.0 / (Minecraft.getInstance().options.chunkSectionFadeInTime().get() * 1000.0)).toFloat(),
            if (Minecraft.getInstance().options.textureFiltering().get() == TextureFilteringMethod.RGSS) 1 else 0
        ))
    }

    @JvmRecord private data class Globals(val projection: Matrix4f, val modelView: Matrix4f, val fogRed: Float, val fogGreen: Float, val fogBlue: Float, val fogAlpha: Float, val environmentalFogStart: Float, val environmentalFogEnd: Float, val renderFogStart: Float, val renderFogEnd: Float, val textureAtlasWidthInverse: Float, val textureAtlasHeightInverse: Float, val subTexelOffsetX: Float, val subTexelOffsetY: Float, val fadeInFactor: Float, val useRgbaTextureFiltering: Int) : DynamicUniformStorage.DynamicUniform {
        override fun write(buffer: ByteBuffer) {
            Std140Builder.intoBuffer(buffer)
                .putMat4f(this.projection)
                .putMat4f(this.modelView)
                .putVec4(this.fogRed, this.fogGreen, this.fogBlue, this.fogAlpha)
                .putVec2(this.environmentalFogStart, this.environmentalFogEnd)
                .putVec2(this.renderFogStart, this.renderFogEnd)
                .putVec2(this.textureAtlasWidthInverse, this.textureAtlasHeightInverse)
                .putVec2(this.subTexelOffsetX, this.subTexelOffsetY)
                .putFloat(this.fadeInFactor)
                .putInt(this.useRgbaTextureFiltering)
                .get()
        }
    }

    @JvmStatic private fun cameraTranslation(chunkBlockPos: Int, cameraBlockPos: Int, cameraPos: Float): Float = (chunkBlockPos - cameraBlockPos) - cameraPos

    @JvmStatic private fun pushConstants(pass: RenderPassBackend, address: Long, size: Int) {
        pass.uncheckedCast<VulkanRenderPass>().pushConstants(address, size)
    }

    @JvmStatic private fun drawBatch(pass: RenderPassBackend, batch: MultiDrawBatch, multiDraw: Boolean) {
        val size = batch.size

        if (!multiDraw) {
            for (i in 0 until size) {
                pass.drawIndexed(MemoryUtil.memGetInt(batch.pBaseVertex + (i.toLong() shl 2)), firstIndex(batch, i),
                    MemoryUtil.memGetInt(batch.pElementCount + (i.toLong() shl 2)), 1)
            }
            return
        }

        if (size > multiDrawScratchCapacity) {
            multiDrawScratch = MemoryUtil.nmemRealloc(multiDrawScratch, size.toLong() * VkMultiDrawIndexedInfoEXT.SIZEOF)
            multiDrawScratchCapacity = size
        }

        for (i in 0 until size) {
            val command = multiDrawScratch + i.toLong() * VkMultiDrawIndexedInfoEXT.SIZEOF
            MemoryUtil.memPutInt(command + VkMultiDrawIndexedInfoEXT.FIRSTINDEX, firstIndex(batch, i))
            MemoryUtil.memPutInt(command + VkMultiDrawIndexedInfoEXT.INDEXCOUNT, MemoryUtil.memGetInt(batch.pElementCount + (i.toLong() shl 2)))
            MemoryUtil.memPutInt(command + VkMultiDrawIndexedInfoEXT.VERTEXOFFSET, MemoryUtil.memGetInt(batch.pBaseVertex + (i.toLong() shl 2)))
        }

        pass.uncheckedCast<VulkanRenderPass>().multiDrawIndexed(MemoryUtil.memIntBuffer(multiDrawScratch, size * (VkMultiDrawIndexedInfoEXT.SIZEOF / 4)), 1, 0, size)
    }

    @JvmStatic private fun drawBatchIndirect(pass: VulkanRenderPass, ring: MappableRingBuffer, view: GpuBuffer.MappedView, batch: MultiDrawBatch) {
        val size = batch.size
        val bytes = size * VkDrawIndexedIndirectCommand.SIZEOF
        val commands = MemoryUtil.memAddress(view.data()) + indirectOffset

        for (i in 0 until size) {
            val command = commands + i.toLong() * VkDrawIndexedIndirectCommand.SIZEOF
            MemoryUtil.memPutInt(command + VkDrawIndexedIndirectCommand.INDEXCOUNT, MemoryUtil.memGetInt(batch.pElementCount + (i.toLong() shl 2)))
            MemoryUtil.memPutInt(command + VkDrawIndexedIndirectCommand.INSTANCECOUNT, 1)
            MemoryUtil.memPutInt(command + VkDrawIndexedIndirectCommand.FIRSTINDEX, firstIndex(batch, i))
            MemoryUtil.memPutInt(command + VkDrawIndexedIndirectCommand.VERTEXOFFSET, MemoryUtil.memGetInt(batch.pBaseVertex + (i.toLong() shl 2)))
            MemoryUtil.memPutInt(command + VkDrawIndexedIndirectCommand.FIRSTINSTANCE, 0)
        }

        pass.drawIndexedIndirect(ring.currentBuffer().slice(indirectOffset.toLong(), bytes.toLong()), size)
        indirectOffset += bytes
    }

    @JvmStatic private fun reserveIndirect(bytes: Int) {
        val previous = indirectRing
        if (previous != null) {
            if (indirectOffset + bytes <= indirectSize) {
                return
            }

            indirectView?.close()
            previous.close()
        }

        indirectSize = Math.max(INDIRECT_INITIAL_SIZE, Math.max(bytes, indirectSize * 2))
        val ring = MappableRingBuffer({ "Sodium indirect draws" }, GpuBuffer.USAGE_MAP_WRITE or USAGE_INDIRECT_PARAMETERS, indirectSize)
        indirectRing = ring
        mapIndirect(ring)
    }

    @JvmStatic private fun mapIndirect(ring: MappableRingBuffer) {
        indirectView = RenderSystem.getDevice().createCommandEncoder().mapBuffer(ring.currentBuffer(), false, true)
        indirectOffset = 0
    }

    @JvmStatic fun endFrame() {
        ShineVulkan.endFrame()
        SssVulkan.endFrame()
        globals08?.endFrame()
        val ring = indirectRing
        if (ring != null) {
            indirectView?.close()
            ring.rotate()
            mapIndirect(ring)
        }
    }

    @JvmStatic private fun firstIndex(batch: MultiDrawBatch, i: Int): Int = (MemoryUtil.memGetAddress(batch.pElementPointer + (i.toLong() shl Pointer.POINTER_SHIFT)) shr 2).toInt()
}
