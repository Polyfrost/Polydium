//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTextureView
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.resources.Identifier
import org.joml.Matrix3x2fc
import org.joml.Matrix4f
//? if >= 26.4 {
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import net.minecraft.client.gui.GuiPipeline
//?}
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.client.renderer.rendertype.TextureTransform
//? if >= 26.1 {
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import net.minecraft.client.renderer.state.gui.BlitRenderState
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
//?} else {
/*import net.minecraft.client.gui.render.state.BlitRenderState
import net.minecraft.client.gui.render.state.GuiElementRenderState
*///?}
//? if >= 26.2 {
import net.minecraft.client.renderer.BindGroupLayouts
//?} else
//import com.mojang.blaze3d.shaders.UniformType

object GuiItemGlint {
    @JvmField var withoutFoil = false

    private val TEXTURE = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png")

    private var pending: BlitRenderState? = null
    private var pendingSprite: TextureAtlasSprite? = null
    private var transformed = false

    @JvmField internal var m00 = 0f

    @JvmField internal var m10 = 0f

    @JvmField internal var m30 = 0f

    @JvmField internal var m01 = 0f

    @JvmField internal var m11 = 0f

    @JvmField internal var m31 = 0f
    private var textures: TextureSetup? = null

    @JvmStatic fun queue(item: ItemStackRenderState, blit: BlitRenderState) {
        if (GuiItemBake.glintOverlay(item)) {
            pending = blit
            pendingSprite = item.uncheckedCast<GuiItemBake.Access>().`polydium$glintSprite`()
        } else {
            pending = null
        }
    }

    @JvmStatic fun clear() {
        pending = null
        transformed = false
    }

    @JvmStatic fun take(element: GuiElementRenderState): GuiElementRenderState? {
        val blit = pending
        if (blit == null || element !== blit) {
            return null
        }
        pending = null
        if ((blit.color() and 0xFFFFFF) == 0) {
            return null
        }
        updateTransform()
        val atlas = blit.textureSetup().texure0() ?: return null
        val sprite = pendingSprite ?: return null
        return Overlay(blit, textures(atlas), sprite)
    }

    @JvmStatic private fun updateTransform() {
        if (transformed) {
            return
        }
        transformed = true
        //? if >= 26.2 {
        val matrix = TextureTransform.GLINT_TEXTURING.createMatrix()
        //?} else {
        /*val matrix = TextureTransform.GLINT_TEXTURING.matrix
        *///?}
        m00 = matrix.m00()
        m10 = matrix.m10()
        m30 = matrix.m30()
        m01 = matrix.m01()
        m11 = matrix.m11()
        m31 = matrix.m31()
    }

    @JvmStatic private fun textures(atlas: GpuTextureView): TextureSetup {
        val glint = Minecraft.getInstance().textureManager.getTexture(TEXTURE)./*? if >= 26.4 {*/textureView()/*?} else {*//*textureView*//*?}*/
        var textures = textures
        if (textures == null || textures.texure0() !== atlas || textures.texure1() !== glint) {
            textures = TextureSetup.doubleTexture(atlas, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST), glint, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR))
            this.textures = textures
        }
        return textures
    }

    @JvmStatic internal fun pack(u: Float, v: Float): Int {
        val pu = Math.round(Math.clamp(u, 0.0F, 1.0F) * 65535.0F)
        val pv = Math.round(Math.clamp(v, 0.0F, 1.0F) * 65535.0F)
        return ((((pv and 0xFF) shl 24) or ((pu ushr 8) shl 16)) or ((pu and 0xFF) shl 8)) or (pv ushr 8)
    }

    // Built after vanilla's pipelines, so it sorts after the item blits of its GUI layer
    private object Pipeline {
        //? if >= 26.4 {
        @JvmField val GLINT: GuiPipeline = GuiPipeline.of { RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/gui_item_glint"))
            .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withColorTargetState(ColorTargetState(BlendFunction.GLINT))
            .build() }
        //?} else {
        /*@JvmField val GLINT: RenderPipeline = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/gui_item_glint"))
            //~ if < 26.3 '"core/gui_item_glint"' -> '"core/gui_item_glint_legacy"' {
            .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint"))
            //~}
            //? if >= 26.2 {
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            //?} else
            //.withSampler("Sampler1").withUniform("Globals", UniformType.UNIFORM_BUFFER)
            //? if >= 26.1 {
            .withColorTargetState(ColorTargetState(BlendFunction.GLINT))
            //?} else
            //.withBlend(BlendFunction.GLINT)
            .build()
        *///?}
    }

    private class Overlay(private val blit: BlitRenderState, private val textures: TextureSetup, private val sprite: TextureAtlasSprite) : GuiElementRenderState {
        override fun buildVertices(consumer: VertexConsumer) {
            val b = this.blit
            val s = this.sprite
            val tint = (b.color() and 0xFFFFFF).toFloat()
            this.vertex(consumer, b.x0().toFloat(), b.y0().toFloat(), b.u0(), b.v0(), s.u0, s.v0, tint)
            this.vertex(consumer, b.x0().toFloat(), b.y1().toFloat(), b.u0(), b.v1(), s.u0, s.v1, tint)
            this.vertex(consumer, b.x1().toFloat(), b.y1().toFloat(), b.u1(), b.v1(), s.u1, s.v1, tint)
            this.vertex(consumer, b.x1().toFloat(), b.y0().toFloat(), b.u1(), b.v0(), s.u1, s.v0, tint)
        }

        // One UV slot that holds the glint's, color holds the atlas UV and z holds the tint
        private fun vertex(consumer: VertexConsumer, x: Float, y: Float, u: Float, v: Float, spriteU: Float, spriteV: Float, tint: Float) {
            val pose = this.blit.pose()
            consumer.addVertex(pose.m00() * x + pose.m10() * y + pose.m20(), pose.m01() * x + pose.m11() * y + pose.m21(), tint)
                .setUv(m00 * spriteU + m10 * spriteV + m30, m01 * spriteU + m11 * spriteV + m31)
                .setColor(pack(u, v))
        }

        override fun pipeline(): /*? if >= 26.4 {*/GuiPipeline/*?} else {*//*RenderPipeline*//*?}*/ = Pipeline.GLINT

        override fun textureSetup(): TextureSetup = this.textures

        override fun scissorArea(): ScreenRectangle? = this.blit.scissorArea()

        override fun bounds(): ScreenRectangle? = this.blit.bounds()
    }
}
//?}
