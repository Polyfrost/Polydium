//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.systems.RenderSystem
//? if >= 26.2 {
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.pipeline.BindGroupLayout
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
//?} else {
/*import com.mojang.blaze3d.textures.TextureFormat
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import java.util.OptionalInt
*///?}
//? if >= 26.3 {
import com.mojang.renderpearl.api.pipeline.UniformType
import org.lwjgl.opengl.GL
import org.lwjgl.system.MemoryStack
//?}
//? if >= 26.4
import com.mojang.renderpearl.api.pipeline.RenderPassLayout
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import it.unimi.dsi.fastutil.ints.IntArrayList
import java.util.Arrays
import java.util.Optional
import net.minecraft.resources.Identifier

object OcclusionDepth {
    const val WIDTH = 320
    const val HEIGHT = 180

    internal const val TEXELS = WIDTH * HEIGHT
    private const val SLOTS = 3
    private const val STILL_INTERVAL = 8
    private const val TEXTURE_USAGE = GpuTexture.USAGE_RENDER_ATTACHMENT or GpuTexture.USAGE_COPY_SRC
    internal const val BUFFER_USAGE = GpuBuffer.USAGE_MAP_READ or GpuBuffer.USAGE_COPY_DST

    //? if >= 26.3 {
    private const val PUSH_CONSTANTS = 16
    private const val WRITE_RED = 1
    private val SAMPLER = BindGroupLayout.builder().withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER).build()

    //? if >= 26.4
    private val LAYOUT = RenderPassLayout.simple("Polydium depth downsample", GpuFormat.R32_FLOAT)
    private val PIPELINE = pipelineBuilder().withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/occlusion_depth")).build()
    private val FETCH_PIPELINE = pipelineBuilder().withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/occlusion_depth_fetch")).withShaderDefine("TEXEL_FETCH").build()

    //?} else if >= 26.2 {
    /*private val PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/occlusion_depth"))
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("DepthSampler").build())
        .withCull(false)
        .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth_gl"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth_gl"))
        .withColorTargetState(ColorTargetState(Optional.empty(), GpuFormat.R32_FLOAT, ColorTargetState.WRITE_RED))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .build()
    *///?} else {
    /*private val PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/occlusion_depth"))
        .withSampler("DepthSampler")
        .withShaderDefine("PACKED_DEPTH")
        .withCull(false)
        .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth_gl"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth_gl"))
        .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
        .build()
    *///?}
    private val RING = arrayOfNulls<Slot>(SLOTS)
    private val FRAME_MATRIX = FloatArray(16)
    private val CAPTURED_MATRIX = FloatArray(16)
    private val LATEST_DEPTH = FloatArray(TEXELS)
    private val LATEST_MATRIX = FloatArray(16)
    private val FRAME_ANIMATED = IntArrayList()
    private val LATEST_EXCLUDED = IntArrayList()

    private var targetView: GpuTextureView? = null
    private var captureDue = false
    private var captureRequested = false

    //? if >= 26.3
    private var mainPassForeign = false
    private var frameX = 0.0
    private var frameY = 0.0
    private var frameZ = 0.0
    private var capturedX = 0.0
    private var capturedY = 0.0
    private var capturedZ = 0.0
    private var framesSinceCapture = STILL_INTERVAL
    private var lastCaptureNanos = 0L
    private var generation = 0L
    private var captures = 0L
    private var latestSequence = 0L
    private var latestVersion = 0L
    private var latestX = 0.0
    private var latestY = 0.0
    private var latestZ = 0.0

    @JvmStatic fun describeFrame(viewProjection: FloatArray, cameraX: Double, cameraY: Double, cameraZ: Double) {
        System.arraycopy(viewProjection, 0, FRAME_MATRIX, 0, FRAME_MATRIX.size)
        frameX = cameraX
        frameY = cameraY
        frameZ = cameraZ
        framesSinceCapture++
        FRAME_ANIMATED.clear()
        captureDue = isCaptureDue()
    }

    @JvmStatic fun addFrameAnimated(blockX: Int, blockY: Int, blockZ: Int, bounds: Int) {
        FRAME_ANIMATED.add(blockX)
        FRAME_ANIMATED.add(blockY)
        FRAME_ANIMATED.add(blockZ)
        FRAME_ANIMATED.add(bounds)
    }

    @JvmStatic fun canCapture(): Boolean = captureDue

    //? if >= 26.3 {
    @JvmStatic fun mainPassForeign(foreign: Boolean) {
        mainPassForeign = foreign
    }

    @JvmStatic fun mainPassForeign(): Boolean = mainPassForeign
    //?}

    @JvmStatic fun requestCapture() {
        captureRequested = true
    }

    @JvmStatic private fun isCaptureDue(): Boolean {
        //? if sodium {
        if (freeSlot() == null || System.nanoTime() - lastCaptureNanos < (if (captureRequested) OcclusionCuller.MIN_INTERVAL else OcclusionCuller.captureInterval()))
            return false

        val moved = frameX != capturedX || frameY != capturedY || frameZ != capturedZ || !Arrays.equals(FRAME_MATRIX, CAPTURED_MATRIX)

        return captureRequested || moved || framesSinceCapture >= STILL_INTERVAL
        //?} else
        //return false
    }

    @JvmStatic fun capture(mainTarget: RenderTarget) {
        val start = System.nanoTime()
        val slot = freeSlot()

        if (!captureDue || slot == null)
            error("Depth capture requested without a described frame or a free slot")

        val targetView = targetView()
        val target = targetView.texture()

        //? if >= 26.3
        val depth = mainTarget.depthTexture ?: return

        //? if >= 26.3 {
        val pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Polydium depth downsample" }/*? if >= 26.4 {*/, LAYOUT/*?}*/, targetView, Optional.empty())
        try {
            val stack = MemoryStack.stackPush()
            try {
                val sizes = stack.malloc(PUSH_CONSTANTS)

                sizes.putInt(depth.getWidth(0)).putInt(depth.getHeight(0)).putInt(WIDTH).putInt(HEIGHT).flip()
                pass.setPipeline(RenderSystem.getCompiledPipeline(if (canGather()) PIPELINE else FETCH_PIPELINE/*? if >= 26.4 {*/, pass.activeSubpass()/*?}*/))
                pass.setUniform("DepthSampler", mainTarget.depthTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
                pass.pushConstants(sizes)
                pass.draw(3, 1, 0, 0)
            } finally {
                stack.close()
            }
        } finally {
            pass.close()
        }
        //?} else if >= 26.2 {
        /*val pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Polydium depth downsample" }, targetView, Optional.empty())
        try {
            pass.setPipeline(PIPELINE)
            pass.bindTexture("DepthSampler", mainTarget.depthTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
            pass.draw(3, 1, 0, 0)
        } finally {
            pass.close()
        }
        *///?} else {
        /*val pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Polydium depth downsample" }, targetView, OptionalInt.empty())
        try {
            pass.setPipeline(PIPELINE)
            pass.bindTexture("DepthSampler", mainTarget.depthTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
            pass.draw(0, 3)
        } finally {
            pass.close()
        }
        *///?}

        val captureGeneration = generation

        slot.pending = true
        slot.sequence = ++captures
        slot.x = frameX
        slot.y = frameY
        slot.z = frameZ
        System.arraycopy(FRAME_MATRIX, 0, slot.matrix, 0, FRAME_MATRIX.size)
        slot.excluded.clear()
        slot.excluded.addAll(FRAME_ANIMATED)
        System.arraycopy(FRAME_MATRIX, 0, CAPTURED_MATRIX, 0, FRAME_MATRIX.size)
        capturedX = frameX
        capturedY = frameY
        capturedZ = frameZ
        framesSinceCapture = 0
        lastCaptureNanos = System.nanoTime()
        captureDue = false
        captureRequested = false

        //? if >= 26.4 {
        RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(target, slot.buffer, 0L, 0)
        RenderSystem.queueFencedTask { complete(slot, captureGeneration) }
        //?} else
        //RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(target, slot.buffer, 0L, { complete(slot, captureGeneration) }, 0)
        GpuWaitMeter.addCullCost(System.nanoTime() - start)
    }

    @JvmStatic fun reset() {
        generation++
        latestVersion = 0L
        captureDue = false
        captureRequested = false
        framesSinceCapture = STILL_INTERVAL
    }

    @JvmStatic fun excludeFromPending(blockX: Int, blockY: Int, blockZ: Int, bounds: Int, drawnThrough: Long) {
        for (slot in RING) {
            if (slot != null && slot.pending && slot.sequence <= drawnThrough) {
                slot.excluded.add(blockX)
                slot.excluded.add(blockY)
                slot.excluded.add(blockZ)
                slot.excluded.add(bounds)
            }
        }
    }

    @JvmStatic fun captureCount(): Long = captures

    @JvmStatic fun latestSequence(): Long = latestSequence

    @JvmStatic fun latestVersion(): Long = latestVersion

    @JvmStatic fun latestDepth(): FloatArray = LATEST_DEPTH

    @JvmStatic fun latestExcluded(): IntArrayList = LATEST_EXCLUDED

    @JvmStatic fun latestMatrix(): FloatArray = LATEST_MATRIX

    @JvmStatic fun latestX(): Double = latestX

    @JvmStatic fun latestY(): Double = latestY

    @JvmStatic fun latestZ(): Double = latestZ

    //? if >= 26.3 {
    @JvmStatic private fun pipelineBuilder(): RenderPipeline.Builder {
        return RenderPipeline.builder()
            .withBindGroupLayout(SAMPLER)
            .withPushConstantSize(PUSH_CONSTANTS)
            .withCull(false)
            .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth"))
            //? if >= 26.4 {
            .withColorTargetState(ColorTargetState(Optional.empty(), WRITE_RED))
            //?} else
            //.withColorTargetState(ColorTargetState(Optional.empty(), GpuFormat.R32_FLOAT, WRITE_RED))
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
    }

    @JvmStatic private fun canGather(): Boolean {
        if ("OpenGL" != RenderSystem.getDevice().deviceInfo.backendName())
            return true

        val caps = GL.getCapabilities()

        return caps.GL_ARB_texture_gather && caps.GL_ARB_gpu_shader5
    }
    //?}

    @JvmStatic private fun complete(slot: Slot, captureGeneration: Long) {
        slot.pending = false

        if (captureGeneration != generation)
            return

        val start = System.nanoTime()

        val view = /*? if >= 26.2 {*/slot.buffer.map(true, false)/*?} else {*//*RenderSystem.getDevice().createCommandEncoder().mapBuffer(slot.buffer, true, false)*//*?}*/
        try {
            view.data().order(ByteOrder.nativeOrder()).asFloatBuffer().get(0, LATEST_DEPTH)
        } finally {
            view.close()
        }

        System.arraycopy(slot.matrix, 0, LATEST_MATRIX, 0, LATEST_MATRIX.size)
        LATEST_EXCLUDED.clear()
        LATEST_EXCLUDED.addAll(slot.excluded)
        latestX = slot.x
        latestY = slot.y
        latestZ = slot.z
        latestSequence = slot.sequence
        latestVersion++
        GpuWaitMeter.addCullCost(System.nanoTime() - start)
    }

    @JvmStatic private fun freeSlot(): Slot? {
        for (index in 0 until SLOTS) {
            val slot = RING[index] ?: Slot().also { RING[index] = it }

            if (!slot.pending)
                return slot
        }

        return null
    }

    @JvmStatic private fun targetView(): GpuTextureView {
        val existing = targetView
        if (existing != null)
            return existing

        val texture = RenderSystem.getDevice().createTexture({ "Polydium occlusion depth" }, TEXTURE_USAGE, /*? if >= 26.2 {*/GpuFormat.R32_FLOAT/*?} else {*//*TextureFormat.RGBA8*//*?}*/, WIDTH, HEIGHT, 1, 1)
        val view = RenderSystem.getDevice().createTextureView(texture)
        targetView = view
        return view
    }

    private class Slot {
        @JvmField val buffer = RenderSystem.getDevice().createBuffer({ "Polydium occlusion readback" }, BUFFER_USAGE, TEXELS.toLong() * java.lang.Float.BYTES)

        @JvmField val matrix = FloatArray(16)

        @JvmField val excluded = IntArrayList()

        @JvmField var pending = false

        @JvmField var sequence = 0L

        @JvmField var x = 0.0

        @JvmField var y = 0.0

        @JvmField var z = 0.0
    }
}
//?}
