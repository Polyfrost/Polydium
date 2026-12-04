//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
//? if >= 26.4 {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?} else
import org.polyfrost.polydium.mixin.client.perf.GuiItemGlintPipelinesAccessor;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.TextureTransform;
//?} else
//import org.polyfrost.polydium.mixin.client.perf.GuiItemGlintTexturingInvoker;
//? if >= 26.1 {
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
//?} else {
/*import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
*///?}
//? if >= 26.2 {
import net.minecraft.client.renderer.BindGroupLayouts;
//?} else
//import com.mojang.blaze3d.shaders.UniformType;
//? if = 1.21.8
//import com.mojang.blaze3d.platform.DepthTestFunction;

public final class GuiItemGlint {
    public static boolean withoutFoil;

    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");

    private static BlitRenderState pending;
    private static TextureAtlasSprite pendingSprite;
    private static boolean transformed;
    private static float m00, m10, m30, m01, m11, m31;
    private static TextureSetup textures;

    private GuiItemGlint() {
    }

    public static void queue(ItemStackRenderState item, BlitRenderState blit) {
        if (GuiItemBake.glintOverlay(item)) {
            pending = blit;
            pendingSprite = ((GuiItemBake.Access) item).polydium$glintSprite();
        } else {
            pending = null;
        }
    }

    public static void clear() {
        pending = null;
        transformed = false;
    }

    public static GuiElementRenderState take(GuiElementRenderState element) {
        if (element != pending) {
            return null;
        }
        BlitRenderState blit = pending;
        pending = null;
        if ((blit.color() & 0xFFFFFF) == 0) {
            return null;
        }
        updateTransform();
        return new Overlay(blit, textures(blit.textureSetup().texure0()), pendingSprite);
    }

    private static void updateTransform() {
        if (transformed) {
            return;
        }
        transformed = true;
        //? if >= 26.2 {
        Matrix4f matrix = TextureTransform.GLINT_TEXTURING.createMatrix();
        //?} elif >= 1.21.11 {
        /*Matrix4f matrix = TextureTransform.GLINT_TEXTURING.getMatrix();
        *///?} else {
        /*Matrix4f previous = RenderSystem.getTextureMatrix();
        GuiItemGlintTexturingInvoker.polydium$setupGlintTexturing(8.0F);
        Matrix4f matrix = RenderSystem.getTextureMatrix();
        RenderSystem.setTextureMatrix(previous);
        *///?}
        m00 = matrix.m00();
        m10 = matrix.m10();
        m30 = matrix.m30();
        m01 = matrix.m01();
        m11 = matrix.m11();
        m31 = matrix.m31();
    }

    private static TextureSetup textures(GpuTextureView atlas) {
        GpuTextureView glint = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE)./*? if >= 26.4 {*//*textureView()*//*?} else {*/getTextureView()/*?}*/;
        if (textures == null || textures.texure0() != atlas || textures.texure1() != glint) {
            //? if >= 1.21.11 {
            textures = TextureSetup.doubleTexture(atlas, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST), glint, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            //?} else
            //textures = TextureSetup.doubleTexture(atlas, glint);
        }
        return textures;
    }

    private static int pack(float u, float v) {
        int pu = Math.round(Math.clamp(u, 0.0F, 1.0F) * 65535.0F);
        int pv = Math.round(Math.clamp(v, 0.0F, 1.0F) * 65535.0F);
        return (pv & 0xFF) << 24 | (pu >>> 8) << 16 | (pu & 0xFF) << 8 | pv >>> 8;
    }

    // Built after vanilla's pipelines, so it sorts after the item blits of its GUI layer
    private static final class Pipeline {
        //? if >= 26.4 {
        /*static final GuiPipeline GLINT = GuiPipeline.of(() -> RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/gui_item_glint"))
            .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withColorTargetState(new ColorTargetState(BlendFunction.GLINT))
            .build());
        *///?} else {
        static final RenderPipeline GLINT = RenderPipeline.builder(GuiItemGlintPipelinesAccessor.polydium$guiTexturedSnippet())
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
            .withColorTargetState(new ColorTargetState(BlendFunction.GLINT))
            //?} else
            //.withBlend(BlendFunction.GLINT)
            // z holds the tint, so turn off 1.21.8's depth test
            //? if = 1.21.8
            //.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false)
            .build();
        //?}
    }

    private static final class Overlay implements GuiElementRenderState {
        private final BlitRenderState blit;
        private final TextureSetup textures;
        private final TextureAtlasSprite sprite;

        Overlay(BlitRenderState blit, TextureSetup textures, TextureAtlasSprite sprite) {
            this.blit = blit;
            this.textures = textures;
            this.sprite = sprite;
        }

        @Override
        //~ if < 1.21.10 'consumer)' -> 'consumer, float depth)'
        public void buildVertices(VertexConsumer consumer) {
            BlitRenderState b = this.blit;
            TextureAtlasSprite s = this.sprite;
            float tint = b.color() & 0xFFFFFF;
            this.vertex(consumer, b.x0(), b.y0(), b.u0(), b.v0(), s.getU0(), s.getV0(), tint);
            this.vertex(consumer, b.x0(), b.y1(), b.u0(), b.v1(), s.getU0(), s.getV1(), tint);
            this.vertex(consumer, b.x1(), b.y1(), b.u1(), b.v1(), s.getU1(), s.getV1(), tint);
            this.vertex(consumer, b.x1(), b.y0(), b.u1(), b.v0(), s.getU1(), s.getV0(), tint);
        }

        // One UV slot that holds the glint's, color holds the atlas UV and z holds the tint
        private void vertex(VertexConsumer consumer, float x, float y, float u, float v, float spriteU, float spriteV, float tint) {
            Matrix3x2fc pose = this.blit.pose();
            consumer.addVertex(pose.m00() * x + pose.m10() * y + pose.m20(), pose.m01() * x + pose.m11() * y + pose.m21(), tint)
                .setUv(m00 * spriteU + m10 * spriteV + m30, m01 * spriteU + m11 * spriteV + m31)
                .setColor(pack(u, v));
        }

        @Override
        public /*? if >= 26.4 {*//*GuiPipeline*//*?} else {*/RenderPipeline/*?}*/ pipeline() {
            return Pipeline.GLINT;
        }

        @Override
        public TextureSetup textureSetup() {
            return this.textures;
        }

        @Override
        public ScreenRectangle scissorArea() {
            return this.blit.scissorArea();
        }

        @Override
        public ScreenRectangle bounds() {
            return this.blit.bounds();
        }
    }
}
//?}
