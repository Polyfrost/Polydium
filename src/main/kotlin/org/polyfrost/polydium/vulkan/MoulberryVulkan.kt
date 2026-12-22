package org.polyfrost.polydium.vulkan

import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.backend.opengl.GlStateManager
import com.mojang.blaze3d.opengl.GlTexture
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.platform.DestFactor
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.platform.SourceFactor
import com.mojang.blaze3d.platform.Window
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.renderpearl.api.commands.CommandEncoder
import com.mojang.renderpearl.api.device.GpuDevice
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.blaze3d.textures.TextureFormat
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
import it.unimi.dsi.fastutil.ints.IntArrayList
import it.unimi.dsi.fastutil.ints.IntOpenHashSet
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Method
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.LongBuffer
import java.util.Arrays
import java.util.IdentityHashMap
import java.util.Optional
import java.util.OptionalInt
import java.util.WeakHashMap
import java.util.concurrent.CompletableFuture
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL31C
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkQueryPoolCreateInfo
import org.polyfrost.polydium.compat.Mods
import org.polyfrost.polydium.vulkan.compat.GpuDeviceLossException
import org.polyfrost.polydium.vulkan.compat.GpuFormat

@Suppress("FunctionNaming") // the plugin points the mods' GlStateManager calls at functions of the same name
object MoulberryVulkan {
    private val VIEWS: MutableList<GpuTextureView?> = ArrayList()
    private val IDS = Object2IntOpenHashMap<GpuTextureView>()
    private val GAPS = IntArrayList()
    private val NEAREST = IntOpenHashSet()
    private val TEXTURE_VIEWS = IdentityHashMap<GpuTexture, GpuTextureView>()
    private val MODS: MutableMap<String, Mod> = HashMap()

    @JvmField internal var identity: GpuBuffer? = null

    init {
        IDS.defaultReturnValue(-1)
    }

    private object Pipelines {
        private val SHADER = Identifier.fromNamespaceAndPath("polydium", "core/imgui")
        private val FORMAT = VertexFormat.builder()
            .add("Position", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 2))
            .add("UV0", VertexFormatElement.UV0)
            .add("Color", VertexFormatElement.COLOR)
            .build()

        @JvmField val IMGUI = pipeline("imgui", BlendFunction.TRANSLUCENT)

        @JvmField val COMPOSITE = pipeline("imgui_composite", BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA))

        @JvmStatic private fun pipeline(name: String, blend: BlendFunction): RenderPipeline {
            val builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/$name"))
                .withVertexShader(SHADER)
                .withFragmentShader(SHADER)
                .withUniform("UBO", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withCull(false)
                .withVertexFormat(FORMAT, VertexFormat.Mode.TRIANGLES)
            VulkanRenderPipeline.withDepth(builder, null)
            return VulkanRenderPipeline.withColor(builder, ColorTargetState(blend)).build()
        }
    }

    @JvmStatic private fun mod(name: String): Mod = MODS.computeIfAbsent(name) { Mod(it) }

    @JvmStatic fun init(mod: String) {
        val m = mod(mod)
        m.addBackendFlags.invoke(m.getIO.invoke(), 8)
        val device = RenderSystem.getDevice()
        if (m.uniforms == null) {
            m.uniforms = device.createBuffer({ "$mod ImGui Uniforms" }, GpuBuffer.USAGE_UNIFORM or GpuBuffer.USAGE_COPY_DST, 64L)
        }
    }

    @JvmStatic fun newFrame(mod: String) {
        if (mod(mod).fontTexture == null) updateFontsTexture(mod)
    }

    @JvmStatic fun updateFontsTexture(mod: String) {
        val m = mod(mod)
        destroyFontsTexture(mod)
        val atlas = m.getFonts.invoke(m.getIO.invoke())
        val width = m.newImInt.invoke()
        val height = m.newImInt.invoke()
        val pixels = m.getTexData.invoke(atlas, width, height) as ByteBuffer
        val w = m.imIntGet.invoke(width) as Int
        val h = m.imIntGet.invoke(height) as Int
        val device = RenderSystem.getDevice()
        val fontTexture = device.createTexture("$mod ImGui Font Atlas", GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, w, h, 1, 1)
        device.createCommandEncoder().writeToTexture(fontTexture, pixels, NativeImage.Format.RGBA, 0, 0, 0, 0, w, h)
        val fontView = device.createTextureView(fontTexture)
        m.fontTexture = fontTexture
        m.fontView = fontView
        m.setTexId.invoke(atlas, viewId(fontView).toLong())
    }

    @JvmStatic fun destroyFontsTexture(mod: String) {
        val m = mod(mod)
        m.fontView?.close()
        m.fontTexture?.close()
        m.fontView = null
        m.fontTexture = null
    }

    @JvmStatic fun renderDrawData(mod: String, drawData: Any): Any? {
        val m = mod(mod)
        val d = m.bind(drawData.javaClass)
        val fbWidth = ((d.displaySizeX.invoke(drawData) as Float) * (d.framebufferScaleX.invoke(drawData) as Float)).toInt()
        val fbHeight = ((d.displaySizeY.invoke(drawData) as Float) * (d.framebufferScaleY.invoke(drawData) as Float)).toInt()
        val cmdListCount = d.cmdListsCount.invoke(drawData) as Int
        if (fbWidth <= 0 || fbHeight <= 0 || cmdListCount <= 0) return null

        val device = RenderSystem.getDevice()
        val encoder = device.createCommandEncoder()
        val drawIdxSize = d.sizeOfImDrawIdx.invoke() as Int
        val vertexBytes = ((d.totalVtxCount.invoke(drawData) as Int).toLong()) * (d.sizeOfImDrawVert.invoke() as Int)
        val indexBytes = ((d.totalIdxCount.invoke(drawData) as Int).toLong()) * drawIdxSize
        if (vertexBytes >= Int.MAX_VALUE || indexBytes >= Int.MAX_VALUE) {
            error("ImGui draw data too large: $vertexBytes vertex bytes, $indexBytes index bytes")
        }

        var vertexHost = m.vertexHost
        if (vertexHost == null || vertexHost.capacity() < vertexBytes) {
            vertexHost = ByteBuffer.allocateDirect(vertexBytes.toInt() + 4096).order(ByteOrder.nativeOrder())
            m.vertexHost = vertexHost
        }
        vertexHost.clear()
        for (i in 0 until cmdListCount) vertexHost.put(d.vtxBufferData.invoke(drawData, i) as ByteBuffer)
        vertexHost.flip()
        var vertexBuffer = m.vertexBuffer
        if (vertexBuffer != null && vertexBuffer.size() < vertexBytes) {
            vertexBuffer.close()
            vertexBuffer = null
        }
        if (vertexBuffer == null) {
            vertexBuffer = device.createBuffer({ "$mod ImGui Vtx" }, GpuBuffer.USAGE_VERTEX or GpuBuffer.USAGE_COPY_DST, vertexBytes + 4096L)
            m.vertexBuffer = vertexBuffer
        }
        encoder.writeToBuffer(vertexBuffer.slice(0L, vertexBytes), vertexHost)

        var indexHost = m.indexHost
        if (indexHost == null || indexHost.capacity() < indexBytes) {
            indexHost = ByteBuffer.allocateDirect(indexBytes.toInt() + 8192).order(ByteOrder.nativeOrder())
            m.indexHost = indexHost
        }
        indexHost.clear()
        for (i in 0 until cmdListCount) indexHost.put(d.idxBufferData.invoke(drawData, i) as ByteBuffer)
        indexHost.flip()
        var indexBuffer = m.indexBuffer
        if (indexBuffer != null && indexBuffer.size() < indexBytes) {
            indexBuffer.close()
            indexBuffer = null
        }
        if (indexBuffer == null) {
            indexBuffer = device.createBuffer({ "$mod ImGui Idx" }, GpuBuffer.USAGE_INDEX or GpuBuffer.USAGE_COPY_DST, indexBytes + 8192L)
            m.indexBuffer = indexBuffer
        }
        encoder.writeToBuffer(indexBuffer.slice(0L, indexBytes), indexHost)

        val uniforms = m.uniforms ?: error("$mod drew ImGui before setting it up")
        val displayX = d.displayPosX.invoke(drawData) as Float
        val displayY = d.displayPosY.invoke(drawData) as Float
        m.setupUniforms(uniforms, encoder, displayX, displayY, d.displaySizeX.invoke(drawData) as Float, d.displaySizeY.invoke(drawData) as Float)
        val target = resize(m.target, fbWidth, fbHeight, "$mod ImGui")
        m.target = target

        val scaleX = d.framebufferScaleX.invoke(drawData) as Float
        val scaleY = d.framebufferScaleY.invoke(drawData) as Float
        val linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
        val nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)
        var last = -1L
        val pass = encoder.createRenderPass({ "$mod ImGui Render Pass" }, target.colorTextureView ?: error("The ImGui target has no color texture"), OptionalInt.of(0))
        try {
            pass.setPipeline(Pipelines.IMGUI)
            pass.setVertexBuffer(0, vertexBuffer)
            pass.setIndexBuffer(indexBuffer, if (drawIdxSize == 2) VertexFormat.IndexType.SHORT else VertexFormat.IndexType.INT)
            pass.setUniform("UBO", uniforms)
            var globalVertexOffset = 0
            var globalIndexOffset = 0
            for (cmdList in 0 until cmdListCount) {
                val cmdBufferSize = d.cmdBufferSize.invoke(drawData, cmdList) as Int
                for (cmdBuf in 0 until cmdBufferSize) {
                    val textureId = d.cmdTextureId.invoke(drawData, cmdList, cmdBuf) as Long
                    if (textureId > 0L && textureId != last) {
                        last = textureId
                        val view = if (textureId <= VIEWS.size) VIEWS[(textureId - 1L).toInt()] else null
                        if (view != null && !view.isClosed) pass.bindTexture("Sampler0", view, if (NEAREST.contains(textureId.toInt())) nearest else linear)
                    }

                    d.cmdClipRect.invoke(drawData, d.clipRect, cmdList, cmdBuf)
                    val clipMinX = Math.max((((d.vec4X.invoke(d.clipRect) as Float) - displayX) * scaleX).toInt(), 0)
                    val clipMinY = Math.max((((d.vec4Y.invoke(d.clipRect) as Float) - displayY) * scaleY).toInt(), 0)
                    val clipMaxX = Math.min((((d.vec4Z.invoke(d.clipRect) as Float) - displayX) * scaleX).toInt(), fbWidth)
                    val clipMaxY = Math.min((((d.vec4W.invoke(d.clipRect) as Float) - displayY) * scaleY).toInt(), fbHeight)
                    if (clipMaxX < clipMinX || clipMaxY < clipMinY) continue
                    if (clipMinX == 0 && clipMaxX == fbWidth && clipMinY == 0 && clipMaxY == fbHeight) {
                        pass.disableScissor()
                    } else {
                        pass.enableScissor(clipMinX, fbHeight - clipMaxY, clipMaxX - clipMinX, clipMaxY - clipMinY)
                    }

                    val indexCount = d.cmdElemCount.invoke(drawData, cmdList, cmdBuf) as Int
                    val firstIndex = (d.cmdIdxOffset.invoke(drawData, cmdList, cmdBuf) as Int) + globalIndexOffset
                    val firstVertex = (d.cmdVtxOffset.invoke(drawData, cmdList, cmdBuf) as Int) + globalVertexOffset
                    pass.drawIndexed(firstVertex, firstIndex, indexCount, 1)
                }
                globalVertexOffset += d.vtxBufferSize.invoke(drawData, cmdList) as Int
                globalIndexOffset += d.idxBufferSize.invoke(drawData, cmdList) as Int
            }
        } finally {
            pass.close()
        }

        cleanupUnusedTextures()
        m.drawn = target
        return target
    }

    @JvmStatic fun viewId(view: GpuTextureView): Int {
        if (view.isClosed) return 0
        val existing = IDS.getInt(view)
        if (existing >= 0) return existing + 1
        val next: Int
        if (!GAPS.isEmpty()) {
            next = GAPS.removeInt(GAPS.size - 1)
            VIEWS.set(next, view)
        } else {
            next = VIEWS.size
            VIEWS.add(view)
        }
        IDS.put(view, next)
        return next + 1
    }

    @JvmStatic fun textureId(texture: Any): Int {
        if (!VulkanActive.active) return (texture as GlTexture).glId()
        val gpuTexture = texture as GpuTexture
        if (gpuTexture.isClosed) return 0
        return viewId(TEXTURE_VIEWS.computeIfAbsent(gpuTexture) { RenderSystem.getDevice().createTextureView(it) })
    }

    @JvmStatic fun getTextureId(view: Any): Long = viewId(view as GpuTextureView).toLong()

    @JvmStatic fun setSampleNearest(id: Long) {
        NEAREST.add(id.toInt())
    }

    @JvmStatic fun setSampleLinear(id: Long) {
        NEAREST.remove(id.toInt())
    }

    @JvmStatic private fun cleanupUnusedTextures() {
        TEXTURE_VIEWS.values.removeIf { view ->
            if (!view.texture().isClosed) return@removeIf false
            view.close()
            true
        }
        for (i in VIEWS.indices) {
            val view = VIEWS[i]
            if (view != null && view.isClosed) {
                GAPS.add(i)
                VIEWS.set(i, null)
                IDS.removeInt(view)
                NEAREST.remove(i + 1)
            }
        }
    }

    @JvmStatic fun composite(main: RenderTarget): RenderTarget? {
        var out = main
        for (name in arrayOf("flashback", "axiom")) {
            if (Mods.loaded(name) && !mod(name).selfComposite) out = mod(name).composite(out)
        }
        return if (out === main) null else out
    }

    @JvmStatic internal fun resize(target: RenderTarget?, width: Int, height: Int, label: String): RenderTarget {
        if (target == null) return TextureTarget(label, width, height, false)
        if (target.width != width || target.height != height) target.resize(width, height)
        return target
    }

    @JvmStatic fun glGetInteger(pname: Int): Int = if (VulkanActive.active) 0 else GL11.glGetInteger(pname)

    @JvmStatic fun _glBindFramebuffer(target: Int, framebuffer: Int) {
        if (!VulkanActive.active) GlStateManager._glBindFramebuffer(target, framebuffer)
    }

    @JvmStatic fun _viewport(x: Int, y: Int, width: Int, height: Int) {
        if (!VulkanActive.active) GlStateManager._viewport(x, y, width, height)
    }

    @JvmStatic fun _bindTexture(texture: Int) {
        if (VulkanActive.active) boundTexture = texture
        else GlStateManager._bindTexture(texture)
    }

    @JvmStatic fun glGetIntegerv(pname: Int, params: IntArray) {
        if (!VulkanActive.active) GL11.glGetIntegerv(pname, params)
    }

    @JvmStatic fun glTexParameteri(target: Int, pname: Int, param: Int) {
        if (!VulkanActive.active) GL11.glTexParameteri(target, pname, param)
        else if (pname == GL11.GL_TEXTURE_MIN_FILTER || pname == GL11.GL_TEXTURE_MAG_FILTER) {
            if (param == GL11.GL_NEAREST) setSampleNearest(boundTexture.toLong())
            else setSampleLinear(boundTexture.toLong())
        }
    }

    @JvmStatic fun _deleteTexture(texture: Int) {
        if (!VulkanActive.active) GlStateManager._deleteTexture(texture)
    }

    private var cullFace = GL11.GL_BACK
    private var boundTexture = 0

    @JvmStatic fun glCullFace(mode: Int) {
        if (VulkanActive.active) cullFace = mode
        else GL11.glCullFace(mode)
    }

    @JvmStatic fun tagCullFace(pipeline: RenderPipeline) {
        if (VulkanActive.active && cullFace == GL11.GL_FRONT) VulkanActive.CULL_FRONT.add(pipeline)
    }

    private var axiomPipelineExt: Class<*>? = null
    private var axiomCullFront: MethodHandle? = null

    @JvmStatic fun cullFront(pipeline: RenderPipeline): Boolean {
        if (VulkanActive.CULL_FRONT.contains(pipeline)) return true
        if (!Mods.loaded("axiom")) return false
        try {
            var pipelineExt = axiomPipelineExt
            if (pipelineExt == null) {
                try {
                    pipelineExt = Class.forName("com.moulberry.axiom.hooks.RenderPipelineExt")
                    axiomCullFront = MethodHandles.publicLookup().findVirtual(pipelineExt, "axiom\$isCullFrontFaces", MethodType.methodType(Boolean::class.java))
                } catch (ignored: ClassNotFoundException) {
                    pipelineExt = Void::class.java
                } catch (ignored: NoSuchMethodException) {
                    pipelineExt = Void::class.java
                }
                axiomPipelineExt = pipelineExt
            }
            val cullFront = axiomCullFront
            return cullFront != null && pipelineExt.isInstance(pipeline) && (cullFront.invoke(pipeline) as Boolean)
        } catch (t: Throwable) {
            throw IllegalStateException("Axiom RenderPipelineExt", t)
        }
    }

    @JvmStatic fun colorFormat(pipeline: RenderPipeline): GpuFormat = if (pipeline.location.toString() == "flashback:pipeline/flashback_blit_depth") GpuFormat.R32_FLOAT else GpuFormat.RGBA8_UNORM

    private var boundDepth: RenderTarget? = null
    private var depthBuffer: GpuBuffer? = null

    @JvmStatic fun bindDepth(target: Any) {
        boundDepth = target as RenderTarget
    }

    @JvmStatic fun glReadPixels(x: Int, y: Int, width: Int, height: Int, format: Int, type: Int, pixels: FloatArray) {
        if (!VulkanActive.active) {
            GL11.glReadPixels(x, y, width, height, format, type, pixels)
            return
        }
        val device = RenderSystem.getDevice()
        val bytes = 4L * width * height
        var buffer = depthBuffer
        if (buffer == null || buffer.size() < bytes) {
            buffer?.close()
            buffer = device.createBuffer({ "Axiom depth readback" }, GpuBuffer.USAGE_COPY_DST or GpuBuffer.USAGE_MAP_READ, bytes)
            depthBuffer = buffer
        }
        val encoder = device.createCommandEncoder()
        val depth = boundDepth?.depthTexture ?: error("Axiom read depth without a bound depth target")
        encoder.copyTextureToBuffer(depth, buffer, 0L, {}, 0, x, y, width, height)
        XaeroVulkan.finish()
        val view = encoder.mapBuffer(buffer.slice(0L, bytes), true, false)
        try {
            view.data().asFloatBuffer().get(pixels, 0, width * height)
        } finally {
            view.close()
        }
        if (VulkanActive.zZeroToOne()) for (i in 0 until width * height) pixels[i] = (pixels[i] + 1.0F) * 0.5F
    }

    @JvmStatic fun readDepth(target: Any, x: Int, y: Int, width: Int, height: Int): CompletableFuture<FloatArray> {
        val future = CompletableFuture<FloatArray>()
        val device = RenderSystem.getDevice()
        val bytes = 4L * width * height
        val buffer = device.createBuffer({ "Axiom depth readback" }, GpuBuffer.USAGE_COPY_DST or GpuBuffer.USAGE_MAP_READ, bytes)
        val encoder = device.createCommandEncoder()
        encoder.copyTextureToBuffer((target as RenderTarget).depthTexture ?: error("The target has no depth texture"), buffer, 0L, object : VulkanCommandEncoder.LossAwareCallback {
            override fun run() {
                try {
                    val view = encoder.mapBuffer(buffer.slice(0L, bytes), true, false)
                    try {
                        val pixels = FloatArray(width * height)
                        view.data().asFloatBuffer().get(pixels)
                        future.complete(pixels)
                    } finally {
                        view.close()
                    }
                } finally {
                    buffer.close()
                }
            }

            override fun onDeviceLost() {
                buffer.close()
                future.completeExceptionally(GpuDeviceLossException("Vulkan device lost before Axiom depth readback completed"))
            }
        }, 0, x, y, width, height)
        return future
    }

    private val FLASHBACK_DOWNLOADS: MutableMap<Any, GpuBuffer> = WeakHashMap()

    @JvmStatic fun startDownload(owner: Any, texture: GpuTexture, width: Int, height: Int) {
        val bytes = 4L * width * height
        var buffer = FLASHBACK_DOWNLOADS[owner]
        if (buffer == null || buffer.size() < bytes) {
            buffer?.close()
            buffer = RenderSystem.getDevice().createBuffer({ "Flashback texture output buffer" }, GpuBuffer.USAGE_COPY_DST or GpuBuffer.USAGE_MAP_READ, bytes)
            FLASHBACK_DOWNLOADS.put(owner, buffer)
        }
        RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(texture, buffer, 0L, {}, 0)
    }

    @JvmStatic fun finishDownload(owner: Any, width: Int, height: Int): Any {
        XaeroVulkan.finish()
        val image = NativeImage(NativeImage.Format.RGBA, width, height, false)
        val view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(FLASHBACK_DOWNLOADS.getValue(owner).slice(0L, 4L * width * height), true, false)
        try {
            MemoryUtil.memCopy(MemoryUtil.memAddress(view.data()), image.pointer, 4L * width * height)
        } finally {
            view.close()
        }
        return image
    }

    @JvmStatic fun closeDownload(owner: Any) {
        FLASHBACK_DOWNLOADS.remove(owner)?.close()
    }

    private val QUERY_POOLS: MutableMap<Int, Long> = HashMap()
    private var nextQuery = 1
    private var activePool = 0L

    @JvmStatic fun glGenQueries(): Int {
        if (!VulkanActive.active) return GL31C.glGenQueries()
        val device = VulkanDevice.current()
        val stack = MemoryStack.stackPush()
        try {
            val createInfo = VkQueryPoolCreateInfo.calloc(stack).`sType$Default`().queryType(VK12.VK_QUERY_TYPE_OCCLUSION).queryCount(1)
            val pointer = stack.callocLong(1)
            VulkanUtils.crashIfFailure(device, VK12.vkCreateQueryPool(device.vkDevice(), createInfo, null, pointer), "Cannot create occlusion query pool")
            QUERY_POOLS.put(nextQuery, pointer.get(0))
        } finally {
            stack.close()
        }
        return nextQuery++
    }

    @JvmStatic fun glBeginQuery(target: Int, id: Int) {
        if (!VulkanActive.active) {
            GL31C.glBeginQuery(target, id)
            return
        }
        activePool = QUERY_POOLS.getValue(id)
        val commandBuffer = VulkanDevice.current().createCommandEncoder().commandBuffer()
        VK12.vkCmdResetQueryPool(commandBuffer, activePool, 0, 1)
        VK12.vkCmdBeginQuery(commandBuffer, activePool, 0, 0)
    }

    @JvmStatic fun glEndQuery(target: Int) {
        if (!VulkanActive.active) GL31C.glEndQuery(target)
        else VK12.vkCmdEndQuery(VulkanDevice.current().createCommandEncoder().commandBuffer(), activePool, 0)
    }

    @JvmStatic fun glGetQueryObjecti(id: Int, pname: Int): Int {
        if (!VulkanActive.active) return GL31C.glGetQueryObjecti(id, pname)
        XaeroVulkan.finish()
        val stack = MemoryStack.stackPush()
        try {
            val result = stack.callocLong(1)
            VulkanUtils.crashIfFailure(VulkanDevice.current(),
                VK12.vkGetQueryPoolResults(VulkanDevice.current().vkDevice(), QUERY_POOLS.getValue(id), 0, 1, result, 8L, VK12.VK_QUERY_RESULT_64_BIT or VK12.VK_QUERY_RESULT_WAIT_BIT),
                "Cannot fetch query result")
            return Math.min(result.get(0), Int.MAX_VALUE.toLong()).toInt()
        } finally {
            stack.close()
        }
    }

    @JvmStatic fun glDeleteQueries(id: Int) {
        if (!VulkanActive.active) {
            GL31C.glDeleteQueries(id)
            return
        }
        val pool = QUERY_POOLS.remove(id)
        if (pool != null) VK12.vkDestroyQueryPool(VulkanDevice.current().vkDevice(), pool, null)
    }

    private var axiomChunksChanged: MethodHandle? = null

    @JvmStatic fun axiomChunksChanged(): Boolean {
        if (!Mods.loaded("axiom")) return false
        try {
            var chunksChanged = axiomChunksChanged
            if (chunksChanged == null) {
                chunksChanged = MethodHandles.publicLookup().findStatic(Class.forName("com.moulberry.axiom.render.ChunkRenderOverrider"),
                    "hasOverridenChunksChanged", MethodType.methodType(Boolean::class.java))
                axiomChunksChanged = chunksChanged
            }
            return chunksChanged.invokeExact() as Boolean
        } catch (t: Throwable) {
            throw IllegalStateException("Axiom ChunkRenderOverrider", t)
        }
    }

    private class ExportHandles(@JvmField val job: MethodHandle, @JvmField val settings: MethodHandle, @JvmField val projection: MethodHandle)

    private var exportHandles: ExportHandles? = null
    private var noExportProjection = false

    @JvmStatic fun useBlockFaceCulling(enabled: Boolean): Boolean {
        if (!enabled || noExportProjection || !Mods.loaded("flashback")) return enabled
        try {
            var handles = exportHandles
            if (handles == null) {
                try {
                    val lookup = MethodHandles.publicLookup()
                    val job = Class.forName("com.moulberry.flashback.exporting.ExportJob")
                    val settings = Class.forName("com.moulberry.flashback.exporting.ExportSettings")
                    handles = ExportHandles(
                        lookup.findStaticGetter(Class.forName("com.moulberry.flashback.Flashback"), "EXPORT_JOB", job),
                        lookup.findVirtual(job, "getSettings", MethodType.methodType(settings)),
                        lookup.findVirtual(settings, "projection", MethodType.methodType(Class.forName("com.moulberry.flashback.combo_options.ExportProjection"))))
                } catch (ignored: ClassNotFoundException) {
                    noExportProjection = true
                    return true
                } catch (ignored: NoSuchMethodException) {
                    noExportProjection = true
                    return true
                }
                exportHandles = handles
            }
            val job = handles.job.invoke()
            return job == null || "ORTHOGRAPHIC" != (handles.projection.invoke(handles.settings.invoke(job)) as Enum<*>).name
        } catch (t: Throwable) {
            throw IllegalStateException("Flashback export settings", t)
        }
    }

    @JvmStatic private fun virtualOr(lookup: MethodHandles.Lookup, owner: Class<*>, name: String, want: MethodType, old: MethodType): MethodHandle {
        try {
            return lookup.findVirtual(owner, name, want)
        } catch (ignored: NoSuchMethodException) {
            return MethodHandles.explicitCastArguments(lookup.findVirtual(owner, name, old), want.insertParameterTypes(0, owner))
        }
    }

    private class Mod(@JvmField val name: String) {
        @JvmField val getIO: MethodHandle

        @JvmField val drawOverlay: MethodHandle

        @JvmField val isActive: MethodHandle

        @JvmField val inGameUi: MethodHandle?

        @JvmField val windowWidth: MethodHandle

        @JvmField val windowHeight: MethodHandle

        @JvmField val frameX: MethodHandle

        @JvmField val frameY: MethodHandle

        @JvmField val frameWidth: MethodHandle

        @JvmField val frameHeight: MethodHandle

        @JvmField val viewportSizeX: MethodHandle

        @JvmField val viewportSizeY: MethodHandle

        @JvmField val addBackendFlags: MethodHandle

        @JvmField val getFonts: MethodHandle

        @JvmField val getTexData: MethodHandle

        @JvmField val setTexId: MethodHandle

        @JvmField val newImInt: MethodHandle

        @JvmField val imIntGet: MethodHandle
        private var drawData: DrawData? = null

        @JvmField var uniforms: GpuBuffer? = null

        @JvmField var vertexBuffer: GpuBuffer? = null

        @JvmField var indexBuffer: GpuBuffer? = null

        @JvmField var quads: GpuBuffer? = null

        @JvmField var vertexHost: ByteBuffer? = null

        @JvmField var indexHost: ByteBuffer? = null

        @JvmField val uniformHost: ByteBuffer = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder())

        @JvmField val quadHost: ByteBuffer = ByteBuffer.allocateDirect(2 * 6 * 20).order(ByteOrder.nativeOrder())

        @JvmField val matrix: FloatArray = FloatArray(16)

        @JvmField val uploaded: FloatArray = FloatArray(16)

        @JvmField var fontTexture: GpuTexture? = null

        @JvmField var fontView: GpuTextureView? = null

        @JvmField var target: RenderTarget? = null

        @JvmField var composite: RenderTarget? = null

        @JvmField var drawn: RenderTarget? = null

        @JvmField val selfComposite: Boolean

        init {
            val flashback = name == "flashback"
            try {
                val lookup = MethodHandles.publicLookup()
                val ui = Class.forName(if (flashback) "com.moulberry.flashback.editor.ui.ReplayUI" else "com.moulberry.axiom.editor.EditorUI")
                val tracker = Class.forName(if (flashback) "com.moulberry.flashback.WindowSizeTracker" else "com.moulberry.axiom.utils.WindowSizeTracker")
                val io = ui.getMethod("getIO")
                val pkg = io.returnType.packageName
                val imInt = Class.forName("$pkg.type.ImInt", true, ui.classLoader)
                val atlas = Class.forName("$pkg.ImFontAtlas", true, ui.classLoader)
                this.getIO = lookup.unreflect(io)
                this.drawOverlay = lookup.findStatic(ui, "drawOverlay", MethodType.methodType(Void.TYPE))
                this.isActive = lookup.findStatic(ui, "isActive", MethodType.methodType(Boolean::class.java))
                this.inGameUi = if (flashback) null
                else lookup.findStatic(Class.forName("com.moulberry.axiom.editor.ImageReferenceWindows"), "hasReferenceInGameUI", MethodType.methodType(Boolean::class.java))
                this.windowWidth = lookup.findStatic(tracker, "getWidth", MethodType.methodType(Int::class.java, Window::class.java))
                this.windowHeight = lookup.findStatic(tracker, "getHeight", MethodType.methodType(Int::class.java, Window::class.java))
                this.frameX = lookup.findStaticGetter(ui, "frameX", Int::class.java)
                this.frameY = lookup.findStaticGetter(ui, "frameY", Int::class.java)
                this.frameWidth = lookup.findStaticGetter(ui, "frameWidth", Int::class.java)
                this.frameHeight = lookup.findStaticGetter(ui, "frameHeight", Int::class.java)
                this.viewportSizeX = lookup.findStaticGetter(ui, "viewportSizeX", Int::class.java)
                this.viewportSizeY = lookup.findStaticGetter(ui, "viewportSizeY", Int::class.java)
                this.addBackendFlags = lookup.findVirtual(io.returnType, "addBackendFlags", MethodType.methodType(Void.TYPE, Int::class.java))
                this.getFonts = lookup.findVirtual(io.returnType, "getFonts", MethodType.methodType(atlas))
                this.getTexData = lookup.findVirtual(atlas, "getTexDataAsRGBA32", MethodType.methodType(ByteBuffer::class.java, imInt, imInt))
                this.setTexId = virtualOr(lookup, atlas, "setTexID", MethodType.methodType(Void.TYPE, Long::class.java), MethodType.methodType(Void.TYPE, Int::class.java))
                this.newImInt = lookup.findConstructor(imInt, MethodType.methodType(Void.TYPE))
                this.imIntGet = lookup.findVirtual(imInt, "get", MethodType.methodType(Int::class.java))
                this.selfComposite = Arrays.stream(ui.fields).anyMatch { field -> field.name == "compositeOnTop" }
            } catch (e: ReflectiveOperationException) {
                throw IllegalStateException("Unsupported $name version for Vulkan", e)
            }
        }

        fun bind(type: Class<*>): DrawData {
            val bound = this.drawData
            if (bound != null && bound.type === type) return bound
            return DrawData(type).also { this.drawData = it }
        }

        fun setupUniforms(uniforms: GpuBuffer, encoder: CommandEncoder, x: Float, y: Float, width: Float, height: Float) {
            val l = x
            val r = x + width
            val t = y
            val b = y + height
            if (VulkanActive.zZeroToOne()) {
                this.matrix[10] = 0.5F
                this.matrix[14] = 0.5F
            } else {
                this.matrix[10] = 1.0F
                this.matrix[14] = 0.0F
            }
            this.matrix[15] = 1.0F
            this.matrix[0] = 2.0F / (r - l)
            this.matrix[5] = 2.0F / (t - b)
            this.matrix[12] = (r + l) / (l - r)
            this.matrix[13] = (t + b) / (b - t)
            if (Arrays.equals(this.matrix, this.uploaded)) return
            System.arraycopy(this.matrix, 0, this.uploaded, 0, 16)
            this.uniformHost.clear()
            this.uniformHost.asFloatBuffer().put(this.matrix)
            encoder.writeToBuffer(uniforms.slice(), this.uniformHost)
        }

        fun composite(main: RenderTarget): RenderTarget {
            this.drawn = null
            if (RenderSystem.isOnRenderThread()) this.drawOverlay.invoke()
            val editor = this.isActive.invoke() as Boolean
            val drawn = this.drawn
            if (!(editor || (this.inGameUi != null && (this.inGameUi.invoke() as Boolean))) || drawn == null) return main

            val window = Minecraft.getInstance().window
            val composite = resize(this.composite, this.windowWidth.invoke(window) as Int, this.windowHeight.invoke(window) as Int, "${this.name} composite")
            this.composite = composite
            var blitFrame = true
            var x1 = 0.0F
            var y1 = 0.0F
            var x2 = 1.0F
            var y2 = 1.0F
            if (editor) {
                val frameWidth = this.frameWidth.invoke() as Int
                val frameHeight = this.frameHeight.invoke() as Int
                blitFrame = frameWidth > 1 && frameHeight > 1
                val viewportX = (this.viewportSizeX.invoke() as Int).toFloat()
                val viewportY = (this.viewportSizeY.invoke() as Int).toFloat()
                x1 = (this.frameX.invoke() as Int) / viewportX
                y1 = (this.frameY.invoke() as Int) / viewportY
                x2 = x1 + frameWidth / viewportX
                y2 = y1 + frameHeight / viewportY
            }

            val vertices = this.quadHost.clear()
            quad(vertices, x1, y1, x2, y2)
            quad(vertices, 0.0F, 0.0F, 1.0F, 1.0F)
            vertices.flip()
            val device = RenderSystem.getDevice()
            val encoder = device.createCommandEncoder()
            var quads = this.quads
            if (quads == null) {
                quads = device.createBuffer({ "${this.name} composite quads" }, GpuBuffer.USAGE_VERTEX or GpuBuffer.USAGE_COPY_DST, vertices.remaining().toLong())
                this.quads = quads
            }
            encoder.writeToBuffer(quads.slice(), vertices)
            var uniform = identity
            if (uniform == null) {
                val matrix = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder())
                matrix.asFloatBuffer().put(floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f))
                uniform = device.createBuffer({ "ImGui composite identity" }, GpuBuffer.USAGE_UNIFORM, matrix)
                identity = uniform
            }

            val pass = encoder.createRenderPass({ "${this.name} composite" }, composite.colorTextureView ?: error("The composite target has no color texture"), OptionalInt.of(0))
            try {
                pass.setPipeline(Pipelines.COMPOSITE)
                pass.setUniform("UBO", uniform)
                pass.setVertexBuffer(0, quads)
                if (blitFrame) {
                    pass.bindTexture("Sampler0", main.colorTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
                    pass.draw(0, 6)
                }
                pass.bindTexture("Sampler0", drawn.colorTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
                pass.draw(6, 6)
            } finally {
                pass.close()
            }
            return composite
        }

        private fun quad(buffer: ByteBuffer, x1: Float, y1: Float, x2: Float, y2: Float) {
            val left = x1 * 2.0F - 1.0F
            val right = x2 * 2.0F - 1.0F
            val bottom = -(y2 * 2.0F - 1.0F)
            val top = -(y1 * 2.0F - 1.0F)
            val corners = arrayOf(floatArrayOf(left, bottom, 0f, 0f), floatArrayOf(right, bottom, 1f, 0f), floatArrayOf(right, top, 1f, 1f), floatArrayOf(left, bottom, 0f, 0f), floatArrayOf(right, top, 1f, 1f), floatArrayOf(left, top, 0f, 1f))
            for (corner in corners) {
                buffer.putFloat(corner[0]).putFloat(corner[1]).putFloat(corner[2]).putFloat(corner[3]).putInt(-1)
            }
        }
    }

    private class DrawData(@JvmField val type: Class<*>) {
        @JvmField val displaySizeX: MethodHandle

        @JvmField val displaySizeY: MethodHandle

        @JvmField val displayPosX: MethodHandle

        @JvmField val displayPosY: MethodHandle

        @JvmField val framebufferScaleX: MethodHandle

        @JvmField val framebufferScaleY: MethodHandle

        @JvmField val cmdListsCount: MethodHandle

        @JvmField val totalVtxCount: MethodHandle

        @JvmField val totalIdxCount: MethodHandle

        @JvmField val sizeOfImDrawVert: MethodHandle

        @JvmField val sizeOfImDrawIdx: MethodHandle

        @JvmField val vtxBufferData: MethodHandle

        @JvmField val idxBufferData: MethodHandle

        @JvmField val cmdBufferSize: MethodHandle

        @JvmField val cmdTextureId: MethodHandle

        @JvmField val cmdClipRect: MethodHandle

        @JvmField val cmdElemCount: MethodHandle

        @JvmField val cmdIdxOffset: MethodHandle

        @JvmField val cmdVtxOffset: MethodHandle

        @JvmField val vtxBufferSize: MethodHandle

        @JvmField val idxBufferSize: MethodHandle

        @JvmField val vec4X: MethodHandle

        @JvmField val vec4Y: MethodHandle

        @JvmField val vec4Z: MethodHandle

        @JvmField val vec4W: MethodHandle

        @JvmField val clipRect: Any

        init {
            val lookup = MethodHandles.publicLookup()
            val f = MethodType.methodType(Float::class.java)
            val i = MethodType.methodType(Int::class.java)
            val iI = MethodType.methodType(Int::class.java, Int::class.java)
            val iII = MethodType.methodType(Int::class.java, Int::class.java, Int::class.java)
            val bI = MethodType.methodType(ByteBuffer::class.java, Int::class.java)
            val vec4 = Class.forName("${type.packageName}.ImVec4", true, type.classLoader)
            this.displaySizeX = lookup.findVirtual(type, "getDisplaySizeX", f)
            this.displaySizeY = lookup.findVirtual(type, "getDisplaySizeY", f)
            this.displayPosX = lookup.findVirtual(type, "getDisplayPosX", f)
            this.displayPosY = lookup.findVirtual(type, "getDisplayPosY", f)
            this.framebufferScaleX = lookup.findVirtual(type, "getFramebufferScaleX", f)
            this.framebufferScaleY = lookup.findVirtual(type, "getFramebufferScaleY", f)
            this.cmdListsCount = lookup.findVirtual(type, "getCmdListsCount", i)
            this.totalVtxCount = lookup.findVirtual(type, "getTotalVtxCount", i)
            this.totalIdxCount = lookup.findVirtual(type, "getTotalIdxCount", i)
            this.sizeOfImDrawVert = lookup.findStatic(type, "sizeOfImDrawVert", i)
            this.sizeOfImDrawIdx = lookup.findStatic(type, "sizeOfImDrawIdx", i)
            this.vtxBufferData = lookup.findVirtual(type, "getCmdListVtxBufferData", bI)
            this.idxBufferData = lookup.findVirtual(type, "getCmdListIdxBufferData", bI)
            this.vtxBufferSize = lookup.findVirtual(type, "getCmdListVtxBufferSize", iI)
            this.idxBufferSize = lookup.findVirtual(type, "getCmdListIdxBufferSize", iI)
            this.cmdBufferSize = lookup.findVirtual(type, "getCmdListCmdBufferSize", iI)
            this.cmdTextureId = virtualOr(lookup, type, "getCmdListCmdBufferTextureId", iII.changeReturnType(Long::class.java), iII)
            val clip = MethodType.methodType(Void.TYPE, vec4, Int::class.java, Int::class.java)
            this.cmdClipRect = try {
                lookup.findVirtual(type, "getCmdListCmdBufferClipRect", clip)
            } catch (ignored: NoSuchMethodException) {
                MethodHandles.permuteArguments(lookup.findVirtual(type, "getCmdListCmdBufferClipRect",
                    MethodType.methodType(Void.TYPE, Int::class.java, Int::class.java, vec4)), clip.insertParameterTypes(0, type), 0, 2, 3, 1)
            }
            this.cmdElemCount = lookup.findVirtual(type, "getCmdListCmdBufferElemCount", iII)
            this.cmdIdxOffset = lookup.findVirtual(type, "getCmdListCmdBufferIdxOffset", iII)
            this.cmdVtxOffset = lookup.findVirtual(type, "getCmdListCmdBufferVtxOffset", iII)
            this.vec4X = lookup.findGetter(vec4, "x", Float::class.java)
            this.vec4Y = lookup.findGetter(vec4, "y", Float::class.java)
            this.vec4Z = lookup.findGetter(vec4, "z", Float::class.java)
            this.vec4W = lookup.findGetter(vec4, "w", Float::class.java)
            this.clipRect = try {
                lookup.findConstructor(vec4, MethodType.methodType(Void.TYPE)).invoke()
            } catch (t: Throwable) {
                throw IllegalStateException(t)
            }
        }
    }
}
