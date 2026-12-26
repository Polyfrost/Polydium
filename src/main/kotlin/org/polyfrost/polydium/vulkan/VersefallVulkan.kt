package org.polyfrost.polydium.vulkan

import com.google.gson.JsonParser
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.DestFactor
import com.mojang.blaze3d.platform.SourceFactor
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.blaze3d.textures.TextureFormat
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
import com.mojang.logging.LogUtils
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.renderpearl.api.pipeline.ShaderType
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.renderpearl.backend.opengl.GlStateManager
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import java.io.IOException
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.util.ArrayDeque
import java.util.Collections
import java.util.IdentityHashMap
import java.util.Optional
import java.util.OptionalDouble
import java.util.OptionalInt
import java.util.WeakHashMap
import java.util.regex.Pattern
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import org.joml.Matrix4f
import org.lwjgl.opengl.GL11
import org.lwjgl.system.MemoryUtil
import org.polyfrost.polydium.client.perf.uncheckedCast

@Suppress("FunctionNaming") // the plugin points the mod's GlStateManager calls at functions of the same name
object VersefallVulkan {
    private val LOGGER = LogUtils.getLogger()
    private const val BLOCK = "VersefallUniforms"
    private val UNIFORM = Pattern.compile("\\buniform\\s+(\\w+)\\s+(\\w+)\\s*;")
    private val UNPROJECTS_DEPTH = setOf("fx_storm", "fx_motion")
    private const val GL_DEPTH = ", d * 2.0 - 1.0, 1.0)"
    private val SAMPLER = Pattern.compile("Sampler(\\d+)")
    private const val GL_READ_FRAMEBUFFER = 0x8CA8
    private const val GL_COLOR_BUFFER_BIT = 0x4000
    private const val GL_DEPTH_BUFFER_BIT = 0x100
    private const val GL_LINEAR = 0x2601

    private val SOURCES: MutableMap<String, String> = HashMap()

    private var blend = false
    private var srcRgb = GL11.GL_ONE
    private var dstRgb = GL11.GL_ZERO
    private var srcAlpha = GL11.GL_ONE
    private var dstAlpha = GL11.GL_ZERO
    private var depthTest = false
    private var depthWrite = true
    private var cull = false
    private var target: RenderTarget? = null
    private var readTarget: RenderTarget? = null

    private val TEXTURE_IDS: MutableMap<GpuTexture, Int> = IdentityHashMap()
    private val TEXTURES = Int2ObjectOpenHashMap<GpuTexture>()
    private val VIEWS: MutableMap<GpuTexture, GpuTextureView> = IdentityHashMap()
    private var nextTexture = 1
    private val TARGET_IDS: MutableMap<RenderTarget, Int> = WeakHashMap()
    private val TARGETS = Int2ObjectOpenHashMap<WeakReference<RenderTarget>>()
    private var nextTarget = 1

    private val PROGRAMS: MutableMap<String, Program> = HashMap()
    private val FAILED: MutableSet<String?> = HashSet()
    private val DEFAULTS: MutableSet<Any> = Collections.newSetFromMap(IdentityHashMap())

    private var vertexHost = MemoryUtil.memAlloc(48 * 64)
    private var indexHost = MemoryUtil.memAlloc(4 * 96)
    private var uniformHost = MemoryUtil.memAlloc(256)
    private var readback: GpuBuffer? = null
    private var uniformBuffer: GpuBuffer? = null
    private var blackView: GpuTextureView? = null

    @JvmStatic internal fun shader(id: Identifier, type: ShaderType, source: String?): String? {
        if (id.namespace != "polydium" || !id.path.startsWith("versefall/")) return source
        return SOURCES[id.path + if (type == ShaderType.VERTEX) ".vsh" else ".fsh"] ?: source
    }

    @JvmStatic fun enableBlend() {
        blend = true
    }

    @JvmStatic fun disableBlend() {
        blend = false
    }

    @JvmStatic fun blendFuncSeparate(srcRgb: Int, dstRgb: Int, srcAlpha: Int, dstAlpha: Int) {
        this.srcRgb = srcRgb
        this.dstRgb = dstRgb
        this.srcAlpha = srcAlpha
        this.dstAlpha = dstAlpha
    }

    @JvmStatic fun enableDepthTest() {
        depthTest = true
    }

    @JvmStatic fun disableDepthTest() {
        depthTest = false
    }

    @JvmStatic fun depthMask(write: Boolean) {
        depthWrite = write
    }

    @JvmStatic fun enableCull() {
        cull = true
    }

    @JvmStatic fun disableCull() {
        cull = false
    }

    @JvmStatic fun colorMaskRaw(r: Boolean, g: Boolean, b: Boolean, a: Boolean) {
    }

    @JvmStatic fun bindTextures(units: IntArray) {
    }

    @JvmStatic fun bindTexture(unit: Int, id: Int) {
    }

    @JvmStatic fun beforeDraw() {
    }

    @JvmStatic fun afterDraw() {
    }

    @JvmStatic fun track(texture: GpuTexture): Int {
        val id = TEXTURE_IDS[texture]
        if (id != null) return id
        TEXTURES.values.removeIf { it.isClosed }
        TEXTURE_IDS.keys.removeIf { it.isClosed }
        VIEWS.entries.removeIf {
            if (!it.key.isClosed) return@removeIf false
            it.value.close()
            true
        }
        val next = nextTexture++
        TEXTURE_IDS[texture] = next
        TEXTURES.put(next, texture)
        return next
    }

    @JvmStatic fun fbo(t: RenderTarget): Int {
        val id = TARGET_IDS[t]
        if (id != null) return id
        TARGETS.values.removeIf { it.get() == null }
        val next = nextTarget++
        TARGET_IDS[t] = next
        TARGETS.put(next, WeakReference(t))
        return next
    }

    @JvmStatic fun bindFramebuffer(kind: Int, fbo: Int) {
        val bound = TARGETS.get(fbo)?.get()
        if (kind == GL_READ_FRAMEBUFFER) readTarget = bound
        else target = bound
    }

    @JvmStatic fun _glBindFramebuffer(kind: Int, fbo: Int) {
        if (VulkanActive.active) bindFramebuffer(kind, fbo)
        else GlStateManager._glBindFramebuffer(kind, fbo)
    }

    @JvmStatic fun _viewport(x: Int, y: Int, width: Int, height: Int) {
        if (!VulkanActive.active) GlStateManager._viewport(x, y, width, height)
    }

    @JvmStatic fun saveState(): IntArray {
        val t = current()
        return intArrayOf(if (blend) 1 else 0, srcRgb, dstRgb, srcAlpha, dstAlpha, if (depthTest) 1 else 0, if (depthWrite) 1 else 0, if (cull) 1 else 0,
            target?.let { fbo(it) } ?: 0, 0, 0, t.width, t.height)
    }

    private fun current(): RenderTarget = target ?: Minecraft.getInstance().mainRenderTarget

    @JvmStatic fun glReadPixels(x: Int, y: Int, width: Int, height: Int, format: Int, type: Int, pixels: ByteBuffer) {
        if (!VulkanActive.active) {
            GL11.glReadPixels(x, y, width, height, format, type, pixels)
            return
        }
        val from = readTarget ?: Minecraft.getInstance().mainRenderTarget
        val device = RenderSystem.getDevice()
        val bytes = 4L * width * height
        var buffer = readback
        if (buffer == null || buffer.size() < bytes) {
            buffer?.close()
            buffer = device.createBuffer({ "Versefall readback" }, GpuBuffer.USAGE_COPY_DST or GpuBuffer.USAGE_MAP_READ, Math.max(bytes, 64L))
            readback = buffer
        }
        val encoder = device.createCommandEncoder()
        encoder.copyTextureToBuffer(color(from), buffer, 0L, {}, 0, x, y, width, height)
        XaeroVulkan.finish()
        encoder.mapBuffer(buffer.slice(0L, bytes), true, false).use { view ->
            MemoryUtil.memCopy(MemoryUtil.memAddress(view.data()), MemoryUtil.memAddress(pixels), Math.min(bytes, pixels.remaining().toLong()))
        }
    }

    private fun color(t: RenderTarget): GpuTexture = t.colorTexture ?: error("The Versefall target has no color texture")

    private fun colorView(t: RenderTarget): GpuTextureView = t.colorTextureView ?: error("The Versefall target has no color texture")

    @JvmStatic fun clear(t: RenderTarget, r: Float, g: Float, b: Float, a: Float) {
        Versefall.BIND.invokeExact(t)
        depthWrite = true
        val argb = channel(a) shl 24 or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        val depth = t.depthTexture
        if (depth != null) encoder.clearColorAndDepthTextures(color(t), argb, depth, 1.0)
        else encoder.clearColorTexture(color(t), argb)
    }

    private fun channel(v: Float): Int = Math.round(Math.clamp(v, 0.0F, 1.0F) * 255.0F)

    @JvmStatic fun clearAlpha(t: RenderTarget, a: Float) {
        Versefall.BIND.invokeExact(t)
        val values = mapOf("ColorModulator" to floatArrayOf(0.0F, 0.0F, 0.0F, a))
        drawQuad(Internal.ALPHA, plainKey(ColorTargetState.WRITE_ALPHA), t, values, null, null, 0.0F, 0.0F, 1.0F, 1.0F)
    }

    @JvmStatic fun copy(from: RenderTarget, to: RenderTarget, bits: Int, filter: Int) {
        val same = from.width == to.width && from.height == to.height
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        if ((bits and GL_COLOR_BUFFER_BIT) != 0) {
            if (same) encoder.copyTextureToTexture(color(from), color(to), 0, 0, 0, 0, 0, from.width, from.height)
            else blit(from, to, filter == GL_LINEAR, 0.0F, 0.0F, 1.0F, 1.0F)
        }
        val fromDepth = from.depthTexture
        val toDepth = to.depthTexture
        if ((bits and GL_DEPTH_BUFFER_BIT) != 0 && fromDepth != null && toDepth != null) {
            check(same) { "Versefall depth blit between different sizes on Vulkan" }
            encoder.copyTextureToTexture(fromDepth, toDepth, 0, 0, 0, 0, 0, from.width, from.height)
        }
        target = null
    }

    @JvmStatic fun blitRegion(from: RenderTarget, to: RenderTarget, x0: Int, y0: Int, x1: Int, y1: Int, linear: Boolean) {
        blit(from, to, linear, x0.toFloat() / from.width, y0.toFloat() / from.height, x1.toFloat() / from.width, y1.toFloat() / from.height)
        target = null
    }

    private fun blit(from: RenderTarget, to: RenderTarget, linear: Boolean, u0: Float, v0: Float, u1: Float, v1: Float) {
        val sampler = RenderSystem.getSamplerCache().getClampToEdge(if (linear) FilterMode.LINEAR else FilterMode.NEAREST)
        drawQuad(Internal.BLIT, plainKey(ColorTargetState.WRITE_ALL), to, emptyMap(), colorView(from), sampler, u0, v0, u1, v1)
    }

    private fun plainKey(writeMask: Int) = Key(false, 0, 0, 0, 0, false, false, false, writeMask, VertexFormat.Mode.QUADS)

    private fun drawQuad(
        program: Program, key: Key, to: RenderTarget, values: Map<String, FloatArray>, view: GpuTextureView?, sampler: GpuSampler?,
        u0: Float, v0: Float, u1: Float, v1: Float
    ) {
        val host = vertexHost.clear()
        quadVertex(host, -1.0F, -1.0F, u0, v0)
        quadVertex(host, 1.0F, -1.0F, u1, v0)
        quadVertex(host, 1.0F, 1.0F, u1, v1)
        quadVertex(host, -1.0F, 1.0F, u0, v1)
        host.flip()
        submit(program, key, to, host, 4, values, Array(program.units.size) { view }, Array(program.units.size) { sampler }, null)
    }

    private fun quadVertex(host: ByteBuffer, x: Float, y: Float, u: Float, v: Float) {
        host.putFloat(x).putFloat(y).putFloat(0.0F)
        host.putFloat(1.0F).putFloat(1.0F).putFloat(1.0F).putFloat(1.0F)
        host.putFloat(u).putFloat(v)
        host.putFloat(0.0F).putFloat(1.0F).putFloat(0.0F)
    }

    @JvmStatic fun load(shader: Any): Boolean {
        if (FAILED.contains(null)) return false
        var name: String? = null
        try {
            name = Versefall.SHADER_NAME.invokeExact(shader) as String
            if (FAILED.contains(name)) return false
            val built = PROGRAMS.containsKey(name)
            if (built && DEFAULTS.contains(shader)) return true
            val json = JsonParser.parseString(read("shaders/core/$name.json")).asJsonObject
            if (!built) {
                val vsh = read("shaders/core/${path(json.get("vertex").asString)}.vsh")
                var fsh = read("shaders/core/${path(json.get("fragment").asString)}.fsh")
                if (VulkanActive.zZeroToOne() && UNPROJECTS_DEPTH.contains(name)) {
                    check(fsh.contains(GL_DEPTH)) { "Unsupported Versefall version, missing '$GL_DEPTH'" }
                    fsh = fsh.replace(GL_DEPTH, ", d, 1.0)")
                }
                val program = Program(name, vsh, fsh)
                check(RenderSystem.getDevice().precompilePipeline(program.pipeline(plainKey(ColorTargetState.WRITE_ALL))).isValid) { "pipeline did not compile" }
                PROGRAMS[name] = program
            }
            val values = (Versefall.SHADER_VALUES.invokeExact(shader) as Map<*, *>).uncheckedCast<MutableMap<String, FloatArray>>()
            values.clear()
            if (json.has("uniforms")) {
                for (element in json.getAsJsonArray("uniforms")) {
                    val uniform = element.asJsonObject
                    val v = uniform.getAsJsonArray("values")
                    values[uniform.get("name").asString] = FloatArray(v.size()) { v.get(it).asFloat }
                }
            }
            DEFAULTS.add(shader)
            return true
        } catch (e: Throwable) {
            FAILED.add(name)
            LOGGER.error("[Versefall] Shader {} could not be made on Vulkan", name, e)
            return false
        }
    }

    @JvmStatic fun release(shader: Any) {
        val name = Versefall.SHADER_NAME.invokeExact(shader) as String
        PROGRAMS.remove(name)
        FAILED.remove(name)
        DEFAULTS.remove(shader)
    }

    private fun path(id: String): String = id.substringAfter(':').removePrefix("core/")

    private fun read(path: String): String {
        val resource = Minecraft.getInstance().resourceManager.getResource(Identifier.fromNamespaceAndPath("spotify_mod", path))
            .orElseThrow { IOException("spotify_mod:$path") }
        return resource.open().use { it.readAllBytes().toString(Charsets.UTF_8) }
    }

    @JvmStatic fun draw(mesh: Any) {
        Versefall.MESH_FLUSH.invokeExact(mesh)
        try {
            val vertices = Versefall.MESH_VERTICES.invokeExact(mesh) as Int
            val shader: Any? = Versefall.SHADER_CURRENT.invokeExact()
            if (vertices == 0 || shader == null || !(Versefall.SHADER_READY.invokeExact(shader) as Boolean)) return
            val program = PROGRAMS[Versefall.SHADER_NAME.invokeExact(shader) as String] ?: return
            if (Versefall.GUI_MODE.invokeExact() as Boolean) {
                val saved = saveState()
                val drawn = Versefall.DRAW_GUI_UNDER.invokeExact(Versefall.MESH_MIN_X.invokeExact(mesh) as Float, Versefall.MESH_MIN_Y.invokeExact(mesh) as Float,
                    Versefall.MESH_MAX_X.invokeExact(mesh) as Float, Versefall.MESH_MAX_Y.invokeExact(mesh) as Float) as Boolean
                if (drawn) {
                    Versefall.RESTORE_STATE.invokeExact(saved)
                }
            }

            val values = (Versefall.SHADER_VALUES.invokeExact(shader) as Map<*, *>).uncheckedCast<MutableMap<String, FloatArray>>()
            values["ColorModulator"] = Versefall.COLOR.clone()
            values["ProjMat"] = Versefall.PROJECTION.get(FloatArray(16))
            values["ModelViewMat"] = Versefall.MODEL_VIEW.get(FloatArray(16))
            val main = Minecraft.getInstance().mainRenderTarget
            values["ScreenSize"] = floatArrayOf(main.width.toFloat(), main.height.toFloat())

            val views = arrayOfNulls<GpuTextureView>(program.units.size)
            val samplers = arrayOfNulls<GpuSampler>(program.units.size)
            for (i in program.units.indices) {
                val id = Versefall.TEXTURES[program.units[i]]
                val texture: GpuTexture? = TEXTURES.get(id)
                if (texture == null || texture.isClosed) continue
                views[i] = VIEWS.computeIfAbsent(texture) { RenderSystem.getDevice().createTextureView(it) }
                val mode = Versefall.SAMPLING.getOrDefault(id, 0)
                val address = if ((mode and 2) != 0) AddressMode.REPEAT else AddressMode.CLAMP_TO_EDGE
                val filter = if ((mode and 1) != 0) FilterMode.LINEAR else FilterMode.NEAREST
                samplers[i] = RenderSystem.getSamplerCache().getSampler(address, address, filter, filter, false)
            }

            val key = Key(blend, srcRgb, dstRgb, srcAlpha, dstAlpha, depthTest, depthTest && depthWrite, cull, ColorTargetState.WRITE_ALL,
                Versefall.MESH_MODE.invokeExact(mesh) as VertexFormat.Mode)
            val data = Versefall.MESH_DATA.invokeExact() as FloatBuffer
            data.flip()
            val bytes = MemoryUtil.memByteBuffer(MemoryUtil.memAddress(data), data.remaining() * 4)
            submit(program, key, current(), bytes, vertices, values, views, samplers, Versefall.GUI_CLIPS.peek())
        } finally {
            Versefall.MESH_DISCARD.invokeExact(mesh)
        }
    }

    private fun submit(
        program: Program, key: Key, to: RenderTarget, vertices: ByteBuffer, count: Int, values: Map<String, FloatArray>,
        views: Array<GpuTextureView?>, samplers: Array<GpuSampler?>, scissor: IntArray?
    ) {
        val fan = key.mode == VertexFormat.Mode.TRIANGLE_FAN
        val indices = if (fan) fanIndices(count) else key.mode.indexCount(count)
        if (indices == 0) return
        val device = RenderSystem.getDevice()
        val memory = VulkanDevice.current().createCommandEncoder().transientMemory()
        val vertexData = memory.uploadGpu(vertices, Format.STRIDE.toLong(), GpuBuffer.USAGE_VERTEX)
        val uniforms = if (program.size == 0) null else uploadUniforms(program, values)
        for (i in program.units.indices) {
            if (views[i]?.isClosed == false) continue
            views[i] = black()
            samplers[i] = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)
        }
        val depth = if (to.useDepth) to.depthTextureView else null
        device.createCommandEncoder().createRenderPass({ "Versefall ${program.name}" }, colorView(to), OptionalInt.empty(), depth, OptionalDouble.empty()).use { pass ->
            pass.setPipeline(program.pipeline(key))
            if (scissor != null) pass.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3])
            pass.setVertexBuffer(0, vertexData.buffer())
            if (uniforms != null) pass.setUniform(BLOCK, uniforms)
            for (i in program.units.indices) {
                pass.bindTexture(program.samplerNames[i], views[i], samplers[i])
            }
            val baseVertex = (vertexData.offset() / Format.STRIDE).toInt()
            if (fan) {
                val fanData = memory.uploadGpu(indexHost, 4L, GpuBuffer.USAGE_INDEX)
                pass.setIndexBuffer(fanData.buffer(), VertexFormat.IndexType.INT)
                pass.drawIndexed(baseVertex, (fanData.offset() / 4).toInt(), indices, 1)
            } else {
                val sequential = RenderSystem.getSequentialBuffer(key.mode)
                pass.setIndexBuffer(sequential.getBuffer(indices), sequential.type())
                pass.drawIndexed(baseVertex, 0, indices, 1)
            }
        }
    }

    private fun uploadUniforms(program: Program, values: Map<String, FloatArray>): GpuBufferSlice {
        val device = RenderSystem.getDevice()
        val size = program.size.toLong()
        var buffer = uniformBuffer
        if (buffer == null || buffer.size() < size) {
            buffer?.close()
            buffer = device.createBuffer({ "Versefall uniforms" }, GpuBuffer.USAGE_UNIFORM or GpuBuffer.USAGE_COPY_DST, Math.max(256L, size))
            uniformBuffer = buffer
        }
        val slice = buffer.slice(0L, size)
        device.createCommandEncoder().writeToBuffer(slice, program.write(values))
        return slice
    }

    private fun black(): GpuTextureView {
        blackView?.let { return it }
        val device = RenderSystem.getDevice()
        val texture = device.createTexture("Versefall unbound texture",
            GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING or GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RGBA8, 1, 1, 1, 1)
        device.createCommandEncoder().clearColorTexture(texture, 0xFF000000.toInt())
        return device.createTextureView(texture).also { blackView = it }
    }

    private fun fanIndices(count: Int): Int {
        val indices = Math.max(0, count - 2) * 3
        if (indexHost.capacity() < indices * 4) indexHost = MemoryUtil.memRealloc(indexHost, Math.max(indices * 4, indexHost.capacity() * 2))
        val out = indexHost.clear()
        for (i in 1 until count - 1) out.putInt(0).putInt(i).putInt(i + 1)
        out.flip()
        return indices
    }

    private data class Key(
        val blend: Boolean, val srcRgb: Int, val dstRgb: Int, val srcAlpha: Int, val dstAlpha: Int, val depthTest: Boolean, val depthWrite: Boolean,
        val cull: Boolean, val writeMask: Int, val mode: VertexFormat.Mode
    )

    private class Uniform(val name: String, val offset: Int, val floats: Int)

    private class Program(val name: String, vsh: String, fsh: String) {
        private val id = Identifier.fromNamespaceAndPath("polydium", "versefall/$name")
        private val uniforms: MutableList<Uniform> = ArrayList()
        private val pipelines: MutableMap<Key, RenderPipeline> = HashMap()
        val size: Int
        val units: IntArray
        val samplerNames: List<String>

        init {
            val loose: MutableMap<String, String> = LinkedHashMap()
            val units: MutableList<Int> = ArrayList()
            collect(vsh, loose, units)
            collect(fsh, loose, units)
            val block = StringBuilder()
            this.size = layout(loose, block)
            this.units = units.toIntArray()
            this.samplerNames = units.map { "Sampler$it" }
            val header = if (this.size == 0) "" else "layout(std140) uniform $BLOCK {\n$block};\n"
            SOURCES[this.id.path + ".vsh"] = rewrite(vsh, header)
            SOURCES[this.id.path + ".fsh"] = rewrite(fsh, header)
        }

        private fun layout(loose: Map<String, String>, block: StringBuilder): Int {
            var offset = 0
            for ((uniform, type) in loose) {
                val (alignment, bytes, floats) = when (type) {
                    "float" -> intArrayOf(4, 4, 1)
                    "vec2" -> intArrayOf(8, 8, 2)
                    "vec3" -> intArrayOf(16, 12, 3)
                    "vec4" -> intArrayOf(16, 16, 4)
                    "mat4" -> intArrayOf(16, 64, 16)
                    else -> error("Unsupported uniform type $type $uniform")
                }
                offset = (offset + alignment - 1) / alignment * alignment
                this.uniforms.add(Uniform(uniform, offset, floats))
                offset += bytes
                block.append("    ").append(type).append(' ').append(uniform).append(";\n")
            }
            return (offset + 15) / 16 * 16
        }

        private fun collect(source: String, loose: MutableMap<String, String>, units: MutableList<Int>) {
            val m = UNIFORM.matcher(source)
            while (m.find()) {
                if (m.group(1).startsWith("sampler")) {
                    val unit = SAMPLER.matcher(m.group(2))
                    check(unit.matches()) { "Unsupported sampler ${m.group(2)}" }
                    val u = unit.group(1).toInt()
                    if (!units.contains(u)) units.add(u)
                } else {
                    loose.putIfAbsent(m.group(2), m.group(1))
                }
            }
        }

        private fun rewrite(source: String, header: String): String {
            val m = UNIFORM.matcher(source)
            val out = StringBuilder()
            while (m.find()) m.appendReplacement(out, if (m.group(1).startsWith("sampler")) "$0" else "")
            m.appendTail(out)
            val version = out.indexOf("#version")
            return out.insert(if (version < 0) 0 else out.indexOf("\n", version) + 1, header).toString()
        }

        fun write(values: Map<String, FloatArray>): ByteBuffer {
            if (uniformHost.capacity() < this.size) uniformHost = MemoryUtil.memRealloc(uniformHost, this.size)
            val out = uniformHost.clear()
            MemoryUtil.memSet(out, 0)
            for (u in this.uniforms) {
                val v = values[u.name] ?: continue
                for (i in 0 until Math.min(u.floats, v.size)) out.putFloat(u.offset + i * 4, v[i])
            }
            return out.limit(this.size)
        }

        fun pipeline(key: Key): RenderPipeline = this.pipelines.computeIfAbsent(key) { k ->
            val builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/versefall/${this.name}/${this.pipelines.size}"))
                .withVertexShader(this.id)
                .withFragmentShader(this.id)
                .withCull(k.cull)
                .withVertexFormat(Format.VERTEX, if (k.mode == VertexFormat.Mode.TRIANGLE_FAN) VertexFormat.Mode.TRIANGLES else k.mode)
            if (this.size > 0) builder.withUniform(BLOCK, UniformType.UNIFORM_BUFFER)
            for (name in this.samplerNames) builder.withSampler(name)
            VulkanRenderPipeline.withDepth(builder, if (k.depthTest) DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, k.depthWrite, 0.0F, 0.0F) else null)
            val blend = if (k.blend)
                Optional.of(BlendFunction(source(k.srcRgb), dest(k.dstRgb), source(k.srcAlpha), dest(k.dstAlpha)))
            else Optional.empty()
            VulkanRenderPipeline.withColor(builder, ColorTargetState(blend, k.writeMask)).build()
        }
    }

    private fun factor(gl: Int): String = when (gl) {
        GL11.GL_ZERO -> "ZERO"
        GL11.GL_ONE -> "ONE"
        GL11.GL_SRC_COLOR -> "SRC_COLOR"
        GL11.GL_ONE_MINUS_SRC_COLOR -> "ONE_MINUS_SRC_COLOR"
        GL11.GL_SRC_ALPHA -> "SRC_ALPHA"
        GL11.GL_ONE_MINUS_SRC_ALPHA -> "ONE_MINUS_SRC_ALPHA"
        GL11.GL_DST_ALPHA -> "DST_ALPHA"
        GL11.GL_ONE_MINUS_DST_ALPHA -> "ONE_MINUS_DST_ALPHA"
        GL11.GL_DST_COLOR -> "DST_COLOR"
        GL11.GL_ONE_MINUS_DST_COLOR -> "ONE_MINUS_DST_COLOR"
        GL11.GL_SRC_ALPHA_SATURATE -> "SRC_ALPHA_SATURATE"
        else -> error("Unknown blend factor $gl")
    }

    private fun source(gl: Int): SourceFactor = SourceFactor.valueOf(factor(gl))

    private fun dest(gl: Int): DestFactor = DestFactor.valueOf(factor(gl))

    private object Format {
        const val STRIDE = 48
        val VERTEX: VertexFormat = VertexFormat.builder()
            .add("Position", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 3))
            .add("Color", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 4))
            .add("UV0", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 2))
            .add("Normal", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 3))
            .build()
    }

    private object Internal {
        private val QUAD = """
            #version 150
            in vec3 Position;
            in vec2 UV0;
            out vec2 texCoord0;
            void main() {
                gl_Position = vec4(Position.xy, 0.0, 1.0);
                texCoord0 = UV0;
            }
        """.trimIndent()
        val BLIT = Program("blit", QUAD, """
            #version 150
            uniform sampler2D Sampler0;
            in vec2 texCoord0;
            out vec4 fragColor;
            void main() {
                fragColor = texture(Sampler0, texCoord0);
            }
        """.trimIndent())
        val ALPHA = Program("clear_alpha", QUAD, """
            #version 150
            uniform vec4 ColorModulator;
            in vec2 texCoord0;
            out vec4 fragColor;
            void main() {
                fragColor = ColorModulator;
            }
        """.trimIndent())
    }

    private object Versefall {
        val TEXTURES: IntArray
        val SAMPLING: Map<Int, Int>
        val GUI_CLIPS: ArrayDeque<IntArray>
        val PROJECTION: Matrix4f
        val MODEL_VIEW: Matrix4f
        val COLOR: FloatArray
        val BIND: MethodHandle
        val RESTORE_STATE: MethodHandle
        val GUI_MODE: MethodHandle
        val DRAW_GUI_UNDER: MethodHandle
        val SHADER_NAME: MethodHandle
        val SHADER_VALUES: MethodHandle
        val SHADER_CURRENT: MethodHandle
        val SHADER_READY: MethodHandle
        val MESH_FLUSH: MethodHandle
        val MESH_DISCARD: MethodHandle
        val MESH_MODE: MethodHandle
        val MESH_VERTICES: MethodHandle
        val MESH_DATA: MethodHandle
        val MESH_MIN_X: MethodHandle
        val MESH_MIN_Y: MethodHandle
        val MESH_MAX_X: MethodHandle
        val MESH_MAX_Y: MethodHandle

        init {
            try {
                val gpu = Class.forName("com.spotifyclient.compat.Gpu")
                val shader = Class.forName("com.spotifyclient.compat.Shader")
                val mesh = Class.forName("com.spotifyclient.compat.Mesh")
                val compat = Class.forName("com.spotifyclient.compat.Compat")
                val float = Float::class.javaPrimitiveType
                TEXTURES = constant(gpu, "textures") as IntArray
                SAMPLING = constant(gpu, "sampling").uncheckedCast<Map<Int, Int>>()
                GUI_CLIPS = constant(gpu, "guiClips").uncheckedCast<ArrayDeque<IntArray>>()
                PROJECTION = constant(gpu, "projection") as Matrix4f
                MODEL_VIEW = constant(gpu, "modelView") as Matrix4f
                COLOR = constant(gpu, "color") as FloatArray
                BIND = method(gpu, "bind", RenderTarget::class.java)
                RESTORE_STATE = method(gpu, "restoreState", IntArray::class.java)
                GUI_MODE = getter(gpu, "guiMode")
                DRAW_GUI_UNDER = method(compat, "drawCollectedGuiUnder", float, float, float, float)
                SHADER_NAME = getter(shader, "name")
                SHADER_VALUES = getter(shader, "values")
                SHADER_CURRENT = getter(shader, "current").asType(MethodType.methodType(Any::class.java))
                SHADER_READY = method(shader, "ready")
                MESH_FLUSH = method(mesh, "flush")
                MESH_DISCARD = method(mesh, "discard")
                MESH_MODE = getter(mesh, "mode")
                MESH_VERTICES = getter(mesh, "vertices")
                MESH_DATA = getter(mesh, "data")
                MESH_MIN_X = getter(mesh, "minX")
                MESH_MIN_Y = getter(mesh, "minY")
                MESH_MAX_X = getter(mesh, "maxX")
                MESH_MAX_Y = getter(mesh, "maxY")
            } catch (e: Throwable) {
                throw IllegalStateException("Unsupported Versefall version for Vulkan", e)
            }
        }

        private fun getter(owner: Class<*>, name: String): MethodHandle = erased(owner, lookup(owner).unreflectGetter(owner.getDeclaredField(name)))

        private fun method(owner: Class<*>, name: String, vararg args: Class<*>?): MethodHandle =
            erased(owner, lookup(owner).unreflect(owner.getDeclaredMethod(name, *args)))

        private fun constant(owner: Class<*>, name: String): Any = getter(owner, name).invoke()

        private fun lookup(owner: Class<*>): MethodHandles.Lookup = MethodHandles.privateLookupIn(owner, MethodHandles.lookup())

        // The mod's own types can't be named here, so its receivers are passed as Object.
        private fun erased(owner: Class<*>, handle: MethodHandle): MethodHandle {
            val type = handle.type()
            return if (type.parameterCount() > 0 && type.parameterType(0) == owner) handle.asType(type.changeParameterType(0, Any::class.java)) else handle
        }
    }
}
