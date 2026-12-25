//~ identifier
package org.polyfrost.polydium.client.perf

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.MeshData
//? if >= 1.21.8
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
//? if >= 1.21.5
import com.mojang.renderpearl.api.commands.RenderPass
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.PostChain
import net.minecraft.client.renderer.PostPass
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.repository.BuiltInPackSource
import net.minecraft.server.packs.resources.Resource
import org.joml.Matrix4d
import org.joml.Matrix4f
import org.joml.Matrix4fc
import org.joml.Vector4d
import org.lwjgl.system.MemoryUtil
import org.polyfrost.polydium.client.PolydiumToggles
import org.polyfrost.polydium.compat.Mods
//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.client.renderer.StagedVertexBuffer
import net.minecraft.client.renderer.SubmitNodeCollection
import net.minecraft.client.renderer.SubmitNodeStorage
import net.minecraft.client.renderer.feature.FeatureFrameContext
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher
import net.minecraft.client.renderer.feature.FeatureRenderer
import net.minecraft.client.renderer.feature.FeatureRendererMap
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase
//? if >= 26.3
import net.minecraft.client.renderer.oit.OitStage
import net.minecraft.client.renderer.rendertype.PreparedRenderType
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.Arrays
//?}

import java.nio.ByteBuffer
import java.util.Optional

interface OutlineScissorPasses {
    fun `polydium$passes`(): List<PostPass> {
        throw UnsupportedOperationException()
    }
}

//? if >= 26.2 {
interface OutlineScissorDrawGroup {
    fun `polydium$draws`(): List<StagedVertexBuffer.Draw> {
        throw UnsupportedOperationException()
    }

    fun `polydium$drawRenderTypes`(): List<PreparedRenderType> {
        throw UnsupportedOperationException()
    }
}
//?}

interface OutlineScissorDraw {
    fun `polydium$trackOutline`() {
        throw UnsupportedOperationException()
    }

    fun `polydium$outlineBoxes`(): FloatArray? {
        throw UnsupportedOperationException()
    }

    fun `polydium$outlineBoxValues`(): Int {
        throw UnsupportedOperationException()
    }
}

interface OutlineScissorModelView {
    fun `polydium$modelView`(): Matrix4fc? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setModelView`(modelView: Matrix4fc?) {
        throw UnsupportedOperationException()
    }
}

object OutlineScissor {
    const val BOX_VALUES = 6

    private const val RASTER_REACH = 2
    private const val SOBEL_REACH = 2
    private const val BLUR_REACH = 4
    private const val MARGIN = RASTER_REACH + SOBEL_REACH + BLUR_REACH
    private const val PASSES = 4
    private const val MIN_CLIP_W = 0.01
    private const val UNMEASURED = 0
    private const val UNBOUNDED = 1
    private const val BOUNDED = 2
    private val IRIS = Mods.loaded("iris")

    private val VANILLA_FILES = arrayOf(
        "post_effect/entity_outline.json",
        "shaders/post/entity_outline.json",
        "shaders/post/entity_sobel.fsh",
        "shaders/post/entity_outline_box_blur.json",
        "shaders/post/entity_outline_box_blur.fsh",
        "shaders/post/blit.json",
        "shaders/post/blit.fsh",
        "shaders/post/blit.vsh",
        "shaders/post/sobel.vsh",
        "shaders/post/blur.vsh",
        "shaders/post/screenquad.vsh",
        "shaders/program/entity_outline.json",
        "shaders/program/entity_sobel.fsh",
        "shaders/program/entity_outline_box_blur.json",
        "shaders/program/entity_outline_box_blur.fsh",
        "shaders/program/blit.json",
        "shaders/program/blit.fsh",
        "shaders/program/blit.vsh",
        "shaders/program/sobel.vsh",
        "shaders/program/blur.vsh",
        "shaders/core/screenquad.vsh",
        "shaders/core/blit_screen.json",
        "shaders/core/blit_screen.vsh",
        "shaders/core/blit_screen.fsh",
        "shaders/core/rendertype_outline.json",
        "shaders/core/rendertype_outline.vsh",
        "shaders/include/dynamictransforms.glsl",
        "shaders/include/projection.glsl"
    )

    //? if >= 26.2 {
    private val PLAIN_EXECUTION: ClassValue<Boolean> = object : ClassValue<Boolean>() {
        override fun computeValue(type: Class<*>): Boolean {
            try {
                //? if >= 26.3 {
                return type.getMethod("executeGroup", FeatureFrameContext::class.java, OitStage::class.java, RenderPass::class.java, Int::class.java, List::class.java, Boolean::class.java).declaringClass === RenderTypeFeatureRenderer::class.java
                //?} else {
                /*return type.getMethod("executeGroup", FeatureFrameContext::class.java, Int::class.java, List::class.java, Boolean::class.java).declaringClass === RenderTypeFeatureRenderer::class.java
                *///?}
            } catch (ignored: NoSuchMethodException) {
                return false
            }
        }
    }
    private val VANILLA_PHASES = Arrays.stream(SubmitNodeCollection::class.java.fields)
        .filter { field -> !Modifier.isStatic(field.modifiers) && FeatureRenderPhase::class.java.isAssignableFrom(field.type) }
        .toList().toTypedArray()
    //?} else {
    /*private val BOX = FloatArray(BOX_VALUES)
    *///?}

    private val PROJECTION = Matrix4f()
    private val MODEL_VIEW = Matrix4d()
    private val CLIP = Matrix4d()
    private val CORNER = Vector4d()

    //? if >= 1.21.8
    private var projectionSlice: GpuBufferSlice? = null
    private var chain: PostChain? = null
    private var passes: List<PostPass> = listOf()
    private var vanilla = false
    private var state = UNMEASURED
    private var blitting = false
    private var minX = 0.0
    private var minY = 0.0
    private var maxX = 0.0
    private var maxY = 0.0

    //? if >= 26.2 {
    //?}

    @JvmStatic fun active(): Boolean = vanilla && PolydiumToggles.outlineScissor

    //? if >= 1.21.8 {
    @JvmStatic fun captureProjection(projection: Matrix4fc, slice: GpuBufferSlice) {
        PROJECTION.set(projection)
        projectionSlice = slice
    }
    //?}

    @JvmStatic fun useChain(current: PostChain?) {
        if (current === chain)
            return
        chain = current
        if (current == null || IRIS) {
            passes = listOf()
            vanilla = false
            return
        }
        passes = current.`polydium$passes`()
        vanilla = passes.size == PASSES && isVanillaChain()
    }

    //? if >= 26.2 {
    @JvmStatic fun beginFrame() {
        state = UNMEASURED
    }

    @JvmStatic fun measure(storage: SubmitNodeStorage?, groupsByPhase: Map<FeatureRenderPhase<*>, List<*>>, renderers: FeatureRendererMap) {
        state = UNBOUNDED
        if (!active() || storage == null || RenderSystem.getProjectionMatrixBuffer() !== projectionSlice || hasModPhase(storage, groupsByPhase))
            return

        resetBounds()
        for (collection in storage.submitsPerOrder.values) {
            val groups = groupsByPhase[collection.outline]
            if (groups == null)
                continue
            for (group in groups) {
                if (!includeGroup(group.uncheckedCast<FeatureRenderDispatcher.PreparedGroup<*>>(), renderers))
                    return
            }
        }
        state = BOUNDED
    }
    //?} else {
    /*@JvmStatic fun beginFrame() {
        resetBounds()
        state = BOUNDED
    }

    @JvmStatic fun measureDraw(vanillaPipeline: Boolean, mesh: MeshData, projection: Matrix4fc?, modelView: Matrix4fc) {
        if (state != BOUNDED || mesh.drawState().vertexCount() == 0)
            return
        if (!vanillaPipeline || projection == null) {
            state = UNBOUNDED
            return
        }
        measureVertices(mesh, BOX, 0)
        CLIP.set(projection).mul(MODEL_VIEW.set(modelView))
        if (!includeBox(BOX, 0))
            state = UNBOUNDED
    }
    *///?}

    //? if >= 1.21.8 && < 26.2 {
    /*@JvmStatic fun levelProjection(): Matrix4fc? {
        return if (RenderSystem.getProjectionMatrixBuffer() === projectionSlice) PROJECTION else null
    }
    *///?}

    @JvmStatic fun measureVertices(mesh: MeshData, boxes: FloatArray, offset: Int) {
        val drawState = mesh.drawState()
        val buffer = mesh.vertexBuffer()
        val count = drawState.vertexCount()
        //? if >= 26.4 {
        val stride = DefaultVertexFormat.POSITION_TEX_COLOR.vertexSize
        if (buffer.remaining() != count * stride) {
        //?} else {
        /*val stride = drawState.format().vertexSize
        if (drawState.format() !== DefaultVertexFormat.POSITION_TEX_COLOR || buffer.remaining() != count * stride) {
        *///?}
            boxes[offset] = Float.NaN
            return
        }

        val address = MemoryUtil.memAddress(buffer)
        val end = address + count.toLong() * stride
        var lowX = Float.POSITIVE_INFINITY
        var lowY = Float.POSITIVE_INFINITY
        var lowZ = Float.POSITIVE_INFINITY
        var highX = Float.NEGATIVE_INFINITY
        var highY = Float.NEGATIVE_INFINITY
        var highZ = Float.NEGATIVE_INFINITY
        var sum = 0.0F
        var vertex = address
        while (vertex < end) {
            val x = MemoryUtil.memGetFloat(vertex)
            val y = MemoryUtil.memGetFloat(vertex + 4L)
            val z = MemoryUtil.memGetFloat(vertex + 8L)
            lowX = Math.min(lowX, x)
            lowY = Math.min(lowY, y)
            lowZ = Math.min(lowZ, z)
            highX = Math.max(highX, x)
            highY = Math.max(highY, y)
            highZ = Math.max(highZ, z)
            sum += x + y + z
            vertex += stride
        }
        boxes[offset] = if (java.lang.Float.isFinite(sum)) lowX else Float.NaN
        boxes[offset + 1] = lowY
        boxes[offset + 2] = lowZ
        boxes[offset + 3] = highX
        boxes[offset + 4] = highY
        boxes[offset + 5] = highZ
    }

    @JvmStatic fun isOutlineChain(current: PostChain): Boolean = active() && current === chain

    @JvmStatic fun isOutlinePass(pass: PostPass): Boolean = active() && passes.contains(pass)

    @JvmStatic fun isBlitting(): Boolean = blitting

    @JvmStatic fun beginBlit() {
        blitting = active()
    }

    @JvmStatic fun endBlit() {
        blitting = false
        state = UNMEASURED
    }

    @JvmStatic fun isEmpty(width: Int, height: Int): Boolean {
        if (state != BOUNDED)
            return false
        return startX(width) >= endX(width) || startY(height) >= endY(height)
    }

    //? if >= 1.21.5 {
    @JvmStatic fun enableScissor(renderPass: RenderPass, width: Int, height: Int) {
        if (state != BOUNDED)
            return
        val startX = startX(width)
        val startY = startY(height)
        renderPass.enableScissor(startX, startY, endX(width) - startX, endY(height) - startY)
    }
    //?} else {
    /*@JvmStatic fun enableGlScissor(width: Int, height: Int): Boolean {
        if (state != BOUNDED)
            return false
        if (isEmpty(width, height)) {
            RenderSystem.enableScissor(0, 0, 0, 0)
            return true
        }
        val startX = startX(width)
        val startY = startY(height)
        RenderSystem.enableScissor(startX, startY, endX(width) - startX, endY(height) - startY)
        return true
    }
    *///?}

    //? if < 1.21.4 {
    /*@JvmStatic fun dropsDepth(chainName: String?, targetName: String): Boolean {
        return PolydiumToggles.outlineScissor && !IRIS && "minecraft:shaders/post/entity_outline.json" == chainName
            && "final" != targetName && isVanillaChain()
    }
    *///?}

    @JvmStatic private fun resetBounds() {
        minX = Double.POSITIVE_INFINITY
        minY = Double.POSITIVE_INFINITY
        maxX = Double.NEGATIVE_INFINITY
        maxY = Double.NEGATIVE_INFINITY
    }

    //? if >= 26.2 {
    @JvmStatic private fun hasModPhase(storage: SubmitNodeStorage, groupsByPhase: Map<FeatureRenderPhase<*>, List<*>>): Boolean {
        for (entry in groupsByPhase.entries) {
            if (!entry.value.isEmpty() && !isVanillaPhase(storage, entry.key))
                return true
        }
        return false
    }

    @JvmStatic private fun isVanillaPhase(storage: SubmitNodeStorage, phase: FeatureRenderPhase<*>): Boolean {
        try {
            for (collection in storage.submitsPerOrder.values) {
                for (field in VANILLA_PHASES) {
                    if (field.get(collection) === phase)
                        return true
                }
            }
        } catch (ignored: IllegalAccessException) {
            return false
        }
        return false
    }

    @JvmStatic private fun includeGroup(group: FeatureRenderDispatcher.PreparedGroup<*>, renderers: FeatureRendererMap): Boolean {
        val renderer = renderers.getOrThrow(group.featureType)
        if (renderer !is RenderTypeFeatureRenderer<*> || !PLAIN_EXECUTION.get(renderer.javaClass))
            return false

        val drawGroup: OutlineScissorDrawGroup = renderer.groups[group.featureGroupIndex]
        val draws = drawGroup.`polydium$draws`()
        val types = drawGroup.`polydium$drawRenderTypes`()
        for (index in draws.indices) {
            if (!includeDraw(draws[index], types[index]))
                return false
        }
        return true
    }

    @JvmStatic private fun includeDraw(draw: StagedVertexBuffer.Draw, type: PreparedRenderType): Boolean {
        if (draw.isEmpty)
            return true
        //? if >= 26.4 {
        val pipeline = type.pipelineProvider().apply(null)
        //?} else {
        /*val pipeline = type.pipeline()
        *///?}
        if (pipeline !== RenderPipelines.OUTLINE_CULL && pipeline !== RenderPipelines.OUTLINE_NO_CULL)
            return false

        val outline = draw
        val boxes = outline.`polydium$outlineBoxes`()
        val modelView = type.`polydium$modelView`()
        if (boxes == null || modelView == null)
            return false

        CLIP.set(PROJECTION).mul(MODEL_VIEW.set(modelView))
        val values = outline.`polydium$outlineBoxValues`()
        var offset = 0
        while (offset < values) {
            if (!includeBox(boxes, offset))
                return false
            offset += BOX_VALUES
        }
        return true
    }
    //?}

    @JvmStatic private fun includeBox(boxes: FloatArray, offset: Int): Boolean {
        for (value in offset until offset + BOX_VALUES) {
            if (!java.lang.Float.isFinite(boxes[value]))
                return false
        }
        for (corner in 0 until 8) {
            val x = boxes[offset + (if ((corner and 1) == 0) 0 else 3)]
            val y = boxes[offset + (if ((corner and 2) == 0) 1 else 4)]
            val z = boxes[offset + (if ((corner and 4) == 0) 2 else 5)]
            CLIP.transform(CORNER.set(x.toDouble(), y.toDouble(), z.toDouble(), 1.0))
            if (!(CORNER.w >= MIN_CLIP_W))
                return false
            val ndcX = CORNER.x / CORNER.w
            val ndcY = CORNER.y / CORNER.w
            if (!java.lang.Double.isFinite(ndcX) || !java.lang.Double.isFinite(ndcY))
                return false
            minX = Math.min(minX, ndcX)
            minY = Math.min(minY, ndcY)
            maxX = Math.max(maxX, ndcX)
            maxY = Math.max(maxY, ndcY)
        }
        return true
    }

    @JvmStatic private fun startX(width: Int): Int = Math.max(0.0, Math.floor((minX + 1.0) * 0.5 * width) - MARGIN).toInt()

    @JvmStatic private fun endX(width: Int): Int = Math.min(width.toDouble(), Math.ceil((maxX + 1.0) * 0.5 * width) + MARGIN).toInt()

    @JvmStatic private fun startY(height: Int): Int = Math.max(0.0, Math.floor((minY + 1.0) * 0.5 * height) - MARGIN).toInt()

    @JvmStatic private fun endY(height: Int): Int = Math.min(height.toDouble(), Math.ceil((maxY + 1.0) * 0.5 * height) + MARGIN).toInt()

    @JvmStatic private fun isVanillaChain(): Boolean {
        for (file in VANILLA_FILES) {
            val resource = Minecraft.getInstance().resourceManager.getResource(Identifier.withDefaultNamespace(file))
            if (resource.isPresent && resource.get().sourcePackId() != BuiltInPackSource.VANILLA_ID)
                return false
        }
        return true
    }
}
