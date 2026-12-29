package org.polyfrost.polydium.vulkan

//? if >= 26.1 {
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.nio.ByteBuffer
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import net.minecraft.client.renderer.state.gui.GuiRenderState
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.network.chat.FormattedText
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import org.joml.Matrix3x2f
import org.lwjgl.system.MemoryUtil

// PolydiumMixinPlugin redirects Melinoe's NanoVG renderer here, by the names and descriptors of its own methods
@Suppress("TooManyFunctions", "LongParameterList") // one function per method of Melinoe's renderer, with its parameters
object MelinoeVulkan {
    private val FORMAT = VertexFormat.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .add("UV0", VertexFormatElement.UV0)
        .add("UV1", VertexFormatElement.UV1)
        .add("UV2", VertexFormatElement.UV2)
        .add("LineWidth", VertexFormatElement.LINE_WIDTH)
        .build()
    private val ROUND_RECT = pipeline("round_rect", false)
    private val ROUND_RECT_TEXTURED = pipeline("round_rect_textured", true)
    private val ROUND_RECT_SHADOW = pipeline("round_rect_shadow", false)
    private const val AA_PADDING = 2.0F
    private const val TEXT_SCALE = 1.0F / 12.0F
    private const val TEXT_SHIFT = 0.2F
    private const val NVG_IMAGE_NEAREST = 1 shl 5
    private val GUI_RENDER_STATE: MethodHandle
    private val SCISSOR_STACK: MethodHandle
    private val SCISSOR_PEEK: MethodHandle

    init {
        val lookup = MethodHandles.privateLookupIn(GuiGraphicsExtractor::class.java, MethodHandles.lookup())
        val scissorStack = Class.forName("${GuiGraphicsExtractor::class.java.name}\$ScissorStack")
        GUI_RENDER_STATE = lookup.findGetter(GuiGraphicsExtractor::class.java, "guiRenderState", GuiRenderState::class.java)
        SCISSOR_STACK = lookup.findGetter(GuiGraphicsExtractor::class.java, "scissorStack", scissorStack)
            .asType(MethodType.methodType(Any::class.java, GuiGraphicsExtractor::class.java))
        SCISSOR_PEEK = lookup.findVirtual(scissorStack, "peek", MethodType.methodType(ScreenRectangle::class.java))
            .asType(MethodType.methodType(ScreenRectangle::class.java, Any::class.java))
    }

    private val IMAGES = HashMap<Int, DynamicTexture>()
    private val NEAREST = HashSet<Int>()
    private val RESOURCE_TEXTURES = HashMap<String, Int>()
    private var invoke: MethodHandle? = null
    private var nextImage = 1
    private var graphics: GuiGraphicsExtractor? = null
    private var scissors = 0
    private var alpha = 1.0F

    private fun pipeline(name: String, textured: Boolean): RenderPipeline {
        val builder = RenderPipeline.builder()
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/melinoe_$name"))
            .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/melinoe_round_rect"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/melinoe_$name"))
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
        if (textured) builder.withSampler("Sampler0")
        return builder.build()
    }

    @JvmStatic fun draw(context: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int, renderContent: Any) {
        var handle = invoke
        if (handle == null) {
            val function0 = Class.forName("kotlin.jvm.functions.Function0", false, renderContent.javaClass.classLoader)
            handle = MethodHandles.publicLookup().findVirtual(function0, "invoke", MethodType.methodType(Any::class.java))
                .asType(MethodType.methodType(Void.TYPE, Any::class.java))
            invoke = handle
        }

        val window = Minecraft.getInstance().window
        val dpr = if (window.screenWidth == 0) 1.0F else window.width.toFloat() / window.screenWidth
        val scale = dpr / window.guiScale
        val pose = context.pose()
        pose.pushMatrix()
        pose.translate(x.toFloat(), y.toFloat())
        pose.scale(scale, scale)
        graphics = context
        alpha = 1.0F
        try {
            handle.invokeExact(renderContent)
        } finally {
            while (scissors > 0) {
                context.disableScissor()
                scissors--
            }
            graphics = null
            pose.popMatrix()
        }
    }

    @JvmStatic fun globalAlpha(value: Float) {
        alpha = Math.clamp(value, 0.0F, 1.0F)
    }

    @JvmStatic fun push() {
        graphics?.pose()?.pushMatrix()
    }

    @JvmStatic fun pop() {
        graphics?.pose()?.popMatrix()
    }

    @JvmStatic fun scale(x: Float, y: Float) {
        graphics?.pose()?.scale(x, y)
    }

    @JvmStatic fun translate(x: Float, y: Float) {
        graphics?.pose()?.translate(x, y)
    }

    @JvmStatic fun rotate(amount: Float) {
        graphics?.pose()?.rotate(amount)
    }

    @JvmStatic fun pushScissor(x: Float, y: Float, w: Float, h: Float) {
        val graphics = graphics ?: return
        graphics.enableScissor(floor(x), floor(y), ceil(x + w), ceil(y + h))
        scissors++
    }

    @JvmStatic fun popScissor() {
        val graphics = graphics
        if (graphics == null || scissors == 0) return
        graphics.disableScissor()
        scissors--
    }

    @JvmStatic fun line(x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float, color: Int) {
        val pose = graphics?.pose() ?: return
        val dx = (x2 - x1).toDouble()
        val dy = (y2 - y1).toDouble()
        pose.pushMatrix()
        pose.translate(x1, y1)
        pose.rotate(Math.atan2(dy, dx).toFloat())
        fill(0.0F, -thickness / 2.0F, Math.hypot(dx, dy).toFloat(), thickness / 2.0F, color, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
        pose.popMatrix()
    }

    @JvmStatic fun drawHalfRoundedRect(x: Float, y: Float, w: Float, h: Float, color: Int, radius: Float, roundTop: Boolean) {
        val top = if (roundTop) radius else 0.0F
        val bottom = if (roundTop) 0.0F else radius
        fill(x, y, x + w, y + h, color, top, top, bottom, bottom, 0.0F)
    }

    @JvmStatic fun rect(x: Float, y: Float, w: Float, h: Float, color: Int, radius: Float) {
        fill(x, y, x + w, y + h, color, radius, radius, radius, radius, 0.0F)
    }

    @JvmStatic fun rect(x: Float, y: Float, w: Float, h: Float, color: Int) {
        fill(x, y, x + w, y + h, color, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
    }

    @JvmStatic fun hollowRect(x: Float, y: Float, w: Float, h: Float, thickness: Float, color: Int, radius: Float) {
        val half = thickness / 2.0F
        val r = radius + half
        fill(x - half, y - half, x + w + half, y + h + half, color, r, r, r, r, thickness)
    }

    @JvmStatic fun gradientRect(x: Float, y: Float, w: Float, h: Float, color1: Int, color2: Int, gradient: Any, radius: Float) {
        val leftToRight = (gradient as Enum<*>).ordinal == 0
        emit(
            x, y, x + w, y + h, color1, if (leftToRight) color2 else color1, color2, if (leftToRight) color1 else color2,
            radius, radius, radius, radius, 0.0F, AA_PADDING, ROUND_RECT, TextureSetup.noTexture()
        )
    }

    @JvmStatic fun dropShadow(x: Float, y: Float, width: Float, height: Float, blur: Float, spread: Float, radius: Float) {
        glow(x, y, width, height, blur, spread, radius, 0x7D000000)
    }

    @JvmStatic fun glow(x: Float, y: Float, width: Float, height: Float, blur: Float, spread: Float, radius: Float, color: Int) {
        val r = radius + spread
        emit(
            x - spread, y - spread, x + width + spread, y + height + spread, color, color, color, color,
            r, r, r, r, blur, AA_PADDING + blur, ROUND_RECT_SHADOW, TextureSetup.noTexture()
        )
    }

    @JvmStatic fun circle(x: Float, y: Float, radius: Float, color: Int) {
        fill(x - radius, y - radius, x + radius, y + radius, color, radius, radius, radius, radius, 0.0F)
    }

    @JvmStatic fun text(text: String, x: Float, y: Float, size: Float, color: Int, font: Any?) {
        val graphics = graphics ?: return
        val pose = graphics.pose()
        pose.pushMatrix()
        pose.translate(x, y + size * TEXT_SHIFT)
        pose.scale(size * TEXT_SCALE, size * TEXT_SCALE)
        graphics.text(Minecraft.getInstance().font, text, 0, 0, fade(color), false)
        pose.popMatrix()
    }

    @JvmStatic fun textShadow(text: String, x: Float, y: Float, size: Float, color: Int, font: Any?) {
        text(text, Math.rint((x + 2.0F).toDouble()).toFloat(), Math.rint((y + 2.0F).toDouble()).toFloat(), size, 0xFF000000.toInt(), font)
        text(text, Math.rint(x.toDouble()).toFloat(), Math.rint(y.toDouble()).toFloat(), size, color, font)
    }

    @JvmStatic fun textWidth(text: String, size: Float, font: Any?): Float = Minecraft.getInstance().font.width(text) * size * TEXT_SCALE

    @JvmStatic fun drawWrappedString(text: String, x: Float, y: Float, w: Float, size: Float, color: Int, font: Any?, lineHeight: Float) {
        val graphics = graphics ?: return
        val mcFont = Minecraft.getInstance().font
        val pose = graphics.pose()
        val lines = mcFont.split(FormattedText.of(text), (w / (size * TEXT_SCALE)).toInt())
        for (i in lines.indices) {
            pose.pushMatrix()
            pose.translate(x, y + size * (TEXT_SHIFT + i * lineHeight))
            pose.scale(size * TEXT_SCALE, size * TEXT_SCALE)
            graphics.text(mcFont, lines[i], 0, 0, fade(color), false)
            pose.popMatrix()
        }
    }

    @JvmStatic fun wrappedTextBounds(text: String, w: Float, size: Float, font: Any?, lineHeight: Float): FloatArray {
        val mcFont = Minecraft.getInstance().font
        val lines = mcFont.split(FormattedText.of(text), (w / (size * TEXT_SCALE)).toInt())
        var widest = 0
        for (line in lines) widest = Math.max(widest, mcFont.width(line))
        return floatArrayOf(0.0F, 0.0F, widest * size * TEXT_SCALE, lines.size * size * lineHeight)
    }

    @JvmStatic fun image(image: Int, x: Float, y: Float, w: Float, h: Float, radius: Float) {
        val texture = IMAGES[image] ?: return
        emit(
            x, y, x + w, y + h, -1, -1, -1, -1, radius, radius, radius, radius, 0.0F, AA_PADDING, ROUND_RECT_TEXTURED,
            TextureSetup.singleTexture(texture.textureView, RenderSystem.getSamplerCache().getClampToEdge(filter(image)))
        )
    }

    @JvmStatic fun image(image: Int, x: Float, y: Float, w: Float, h: Float) {
        image(image, x, y, w, h, 0.0F)
    }

    @JvmStatic fun resourceTexture(path: String): Int {
        val cached = RESOURCE_TEXTURES[path]
        if (cached != null) return cached
        val id = loadTexture(path)
        RESOURCE_TEXTURES[path] = id
        return id
    }

    private fun loadTexture(path: String): Int {
        try {
            var location = Identifier.parse(path)
            if (!location.path.startsWith("textures/")) location = location.withPrefix("textures/")
            val resource = Minecraft.getInstance().resourceManager.getResource(location)
            if (resource.isEmpty) return -1
            val image = resource.get().open().use { NativeImage.read(it) }
            val id = nextImage++
            IMAGES[id] = DynamicTexture({ "melinoe_image_$id" }, image)
            NEAREST.add(id)
            return id
        } catch (ignored: Exception) {
            return -1
        }
    }

    @JvmStatic fun texturedRect(path: String, x: Float, y: Float, w: Float, h: Float, radius: Float): Boolean {
        val id = resourceTexture(path)
        if (id == -1) return false
        image(id, x, y, w, h, radius)
        return true
    }

    @JvmStatic fun texturedSubRect(path: String, dx: Float, dy: Float, dw: Float, dh: Float, u0: Float, v0: Float, u1: Float, v1: Float): Boolean {
        val id = resourceTexture(path)
        val texture = IMAGES[id]
        if (texture == null || u1 <= u0 || v1 <= v0) return false
        graphics?.blit(
            texture.textureView, RenderSystem.getSamplerCache().getClampToEdge(filter(id)),
            Math.round(dx), Math.round(dy), Math.round(dx + dw), Math.round(dy + dh), u0, u1, v0, v1
        )
        return true
    }

    @JvmStatic fun nvgCreate(flags: Int): Long =
        if (VulkanActive.active) 0L else nanoVG("NanoVGGL3", "nvgCreate", MethodType.methodType(Long::class.java, Int::class.java)).invokeExact(flags) as Long

    @JvmStatic fun nvgCreateImageRGBA(ctx: Long, w: Int, h: Int, imageFlags: Int, data: ByteBuffer): Int {
        if (!VulkanActive.active) {
            return nanoVG("NanoVG", "nvgCreateImageRGBA", MethodType.methodType(Int::class.java, Long::class.java, Int::class.java, Int::class.java, Int::class.java, ByteBuffer::class.java))
                .invokeExact(ctx, w, h, imageFlags, data) as Int
        }
        val image = NativeImage(w, h, false)
        MemoryUtil.memCopy(MemoryUtil.memAddress(data), image.pointer, w.toLong() * h * 4)
        val id = nextImage++
        IMAGES[id] = DynamicTexture({ "melinoe_image_$id" }, image)
        if ((imageFlags and NVG_IMAGE_NEAREST) != 0) NEAREST.add(id)
        return id
    }

    @JvmStatic fun nvgDeleteImage(ctx: Long, image: Int) {
        if (!VulkanActive.active) {
            nanoVG("NanoVG", "nvgDeleteImage", MethodType.methodType(Void.TYPE, Long::class.java, Int::class.java)).invokeExact(ctx, image)
            return
        }
        val texture = IMAGES.remove(image)
        NEAREST.remove(image)
        texture?.close()
    }

    private fun nanoVG(owner: String, name: String, type: MethodType): MethodHandle =
        MethodHandles.publicLookup().findStatic(Class.forName("org.lwjgl.nanovg.$owner", true, MelinoeVulkan::class.java.classLoader), name, type)

    private fun filter(image: Int): FilterMode = if (NEAREST.contains(image)) FilterMode.NEAREST else FilterMode.LINEAR

    private fun floor(value: Float): Int = Math.floor(value.toDouble()).toInt()

    private fun ceil(value: Float): Int = Math.ceil(value.toDouble()).toInt()

    private fun fill(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, tl: Float, tr: Float, br: Float, bl: Float, edge: Float) {
        emit(x0, y0, x1, y1, color, color, color, color, tl, tr, br, bl, edge, AA_PADDING, ROUND_RECT, TextureSetup.noTexture())
    }

    private fun emit(
        x0: Float, y0: Float, x1: Float, y1: Float, tlColor: Int, trColor: Int, brColor: Int, blColor: Int,
        tl: Float, tr: Float, br: Float, bl: Float, edge: Float, padding: Float, pipeline: RenderPipeline, textureSetup: TextureSetup
    ) {
        val topLeft = fade(tlColor)
        val topRight = fade(trColor)
        val bottomRight = fade(brColor)
        val bottomLeft = fade(blColor)
        val graphics = graphics
        if (graphics == null || ((topLeft or topRight or bottomRight or bottomLeft) and 0xFF000000.toInt()) == 0) return
        val left = Math.min(x0, x1)
        val top = Math.min(y0, y1)
        val right = Math.max(x0, x1)
        val bottom = Math.max(y0, y1)
        val halfWidth = (right - left) * 0.5F
        val halfHeight = (bottom - top) * 0.5F
        if (halfWidth <= 0.0F || halfHeight <= 0.0F) return

        val radius = Math.min(Math.max(Math.max(tl, tr), Math.max(br, bl)), Math.min(halfWidth, halfHeight))
        val scale = Math.max(1.0F, Math.max(Math.max(halfWidth, halfHeight) / 4095.0F, radius / 63.75F))

        val pose = Matrix3x2f(graphics.pose())
        val quadX0 = floor(left - padding)
        val quadY0 = floor(top - padding)
        val quadX1 = ceil(right + padding)
        val quadY1 = ceil(bottom + padding)
        val area = ScreenRectangle(quadX0, quadY0, quadX1 - quadX0, quadY1 - quadY0).transformMaxBounds(pose)
        try {
            val stack: Any? = SCISSOR_STACK.invokeExact(graphics)
            val scissor = SCISSOR_PEEK.invokeExact(stack) as ScreenRectangle?
            val state = GUI_RENDER_STATE.invokeExact(graphics) as GuiRenderState
            state.addGuiElement(
                Element(
                    pose, quadX0.toFloat(), quadY0.toFloat(), quadX1.toFloat(), quadY1.toFloat(), (left + right) * 0.5F, (top + bottom) * 0.5F, scale,
                    topLeft, topRight, bottomRight, bottomLeft, fixedPoint(halfWidth / scale), fixedPoint(halfHeight / scale),
                    packRadius(tl / scale) or (packRadius(tr / scale) shl 8), packRadius(br / scale) or (packRadius(bl / scale) shl 8),
                    edge / scale, pipeline, textureSetup,
                    scissor, if (scissor != null) scissor.intersection(area) else area
                )
            )
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    private fun fade(color: Int): Int = if (alpha >= 1.0F) color else ARGB.multiplyAlpha(color, alpha)

    private fun fixedPoint(value: Float): Int = Math.round(value * 8.0F).coerceIn(-32768, 32767)

    private fun packRadius(radius: Float): Int = Math.round(Math.clamp(radius, 0.0F, 63.75F) * 4.0F).coerceIn(0, 255)

    private class Element(
        private val pose: Matrix3x2f,
        private val x0: Float,
        private val y0: Float,
        private val x1: Float,
        private val y1: Float,
        private val centerX: Float,
        private val centerY: Float,
        private val scale: Float,
        private val topLeftColor: Int,
        private val topRightColor: Int,
        private val bottomRightColor: Int,
        private val bottomLeftColor: Int,
        private val packedHalfWidth: Int,
        private val packedHalfHeight: Int,
        private val packedRadiiTop: Int,
        private val packedRadiiBottom: Int,
        private val edgeWidth: Float,
        private val pipeline: RenderPipeline,
        private val textureSetup: TextureSetup,
        private val scissorArea: ScreenRectangle?,
        private val bounds: ScreenRectangle?,
    ) : GuiElementRenderState {
        override fun buildVertices(consumer: VertexConsumer) {
            vertex(consumer, x0, y0, topLeftColor)
            vertex(consumer, x0, y1, bottomLeftColor)
            vertex(consumer, x1, y1, bottomRightColor)
            vertex(consumer, x1, y0, topRightColor)
        }

        private fun vertex(consumer: VertexConsumer, x: Float, y: Float, color: Int) {
            consumer.addVertexWith2DPose(pose, x, y)
                .setColor(color)
                .setUv((x - centerX) / scale, (y - centerY) / scale)
                .setUv1(packedHalfWidth, packedHalfHeight)
                .setUv2(packedRadiiTop, packedRadiiBottom)
                .setLineWidth(edgeWidth)
        }

        override fun pipeline(): RenderPipeline = pipeline

        override fun textureSetup(): TextureSetup = textureSetup

        override fun scissorArea(): ScreenRectangle? = scissorArea

        override fun bounds(): ScreenRectangle? = bounds
    }
}
//?}
