//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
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
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
//?} else
//import org.polyfrost.polydium.mixin.client.perf.GuiItemGlintPipelinesAccessor;
import net.minecraft.client.renderer.rendertype.TextureTransform;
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
//? if >= 1.21.11 && < 26.3 {
/*//? if >= 26.1 {
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
//?} else
//import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//? if >= 26.2 {
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
//?} else
//import com.mojang.blaze3d.vertex.VertexFormat;
*///?}

public final class GuiItemGlint {
    public static boolean withoutFoil;
    /** Glint UV texture of the atlas slot being drawn, while its foil is captured. */
    public static GpuTextureView capture;
    /** Glint UV texture of the atlas that handed out the last item slot. */
    public static GpuTextureView atlasGlintUvs;

    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");

    private static BlitRenderState pending;
    private static TextureAtlasSprite pendingSprite;
    private static GpuTextureView pendingGlintUvs;
    private static boolean transformed;
    private static float m00, m10, m30, m01, m11, m31;
    private static TextureSetup textures;
    private static TextureSetup foilTextures;

    private GuiItemGlint() {
    }

    public static void queue(ItemStackRenderState item, BlitRenderState blit) {
        pendingGlintUvs = null;
        if (GuiItemBake.glintOverlay(item)) {
            pending = blit;
            pendingSprite = ((GuiItemBake.Access) item).polydium$glintSprite();
        } else if (atlasGlintUvs != null && GuiItemBake.foilOverlay(item)) {
            pending = blit;
            pendingSprite = null;
            pendingGlintUvs = atlasGlintUvs;
        } else {
            pending = null;
        }
    }

    public static void clear() {
        pending = null;
        transformed = false;
        capture = null;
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
        GpuTextureView atlas = blit.textureSetup().texure0();
        //? if >= 1.21.11 && < 26.3 {
        /*if (pendingGlintUvs != null) {
            return new Overlay(blit, foilTextures(atlas, pendingGlintUvs), null, Pipeline.FOIL);
        }
        *///?}
        return new Overlay(blit, textures(atlas), pendingSprite, Pipeline.GLINT);
    }

    private static void updateTransform() {
        if (transformed) {
            return;
        }
        transformed = true;
        //? if >= 26.2 {
        Matrix4f matrix = TextureTransform.GLINT_TEXTURING.createMatrix();
        //?} else {
        /*Matrix4f matrix = TextureTransform.GLINT_TEXTURING.getMatrix();
        *///?}
        m00 = matrix.m00();
        m10 = matrix.m10();
        m30 = matrix.m30();
        m01 = matrix.m01();
        m11 = matrix.m11();
        m31 = matrix.m31();
    }

    private static TextureSetup textures(GpuTextureView atlas) {
        GpuTextureView glint = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE)./*? if >= 26.4 {*/textureView()/*?} else {*//*getTextureView()*//*?}*/;
        if (textures == null || textures.texure0() != atlas || textures.texure1() != glint) {
            textures = TextureSetup.doubleTexture(atlas, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST), glint, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
        }
        return textures;
    }

    private static TextureSetup foilTextures(GpuTextureView atlas, GpuTextureView glintUvs) {
        TextureSetup base = textures(atlas);
        if (foilTextures == null || foilTextures.texure0() != atlas || foilTextures.texure1() != base.texure1() || foilTextures.texure2() != glintUvs) {
            foilTextures = new TextureSetup(atlas, base.texure1(), glintUvs, base.sampler0(), base.sampler1(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        }
        return foilTextures;
    }

    private static int pack(float u, float v) {
        int pu = Math.round(Math.clamp(u, 0.0F, 1.0F) * 65535.0F);
        int pv = Math.round(Math.clamp(v, 0.0F, 1.0F) * 65535.0F);
        return (pv & 0xFF) << 24 | (pu >>> 8) << 16 | (pu & 0xFF) << 8 | pv >>> 8;
    }

    // Built after vanilla's pipelines, so it sorts after the item blits of its GUI layer
    private static final class Pipeline {
        //? if >= 26.4 {
        static final GuiPipeline GLINT = GuiPipeline.of(() -> RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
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
        //?} else {
        /*static final RenderPipeline GLINT = RenderPipeline.builder(GuiItemGlintPipelinesAccessor.polydium$guiTexturedSnippet())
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
            .build();
        *///?}

        //? if >= 1.21.11 && < 26.3 {
        /*static final RenderPipeline FOIL = RenderPipeline.builder(GuiItemGlintPipelinesAccessor.polydium$guiTexturedSnippet())
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/gui_item_glint_foil"))
            .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint_legacy"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint_legacy"))
            .withShaderDefine("CAPTURED")
            //? if >= 26.2 {
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
            //?} else
            //.withSampler("Sampler1").withSampler("Sampler2").withUniform("Globals", UniformType.UNIFORM_BUFFER)
            //? if >= 26.1 {
            .withColorTargetState(new ColorTargetState(BlendFunction.GLINT))
            //?} else
            //.withBlend(BlendFunction.GLINT)
            .build();
        *///?}
    }

    //? if >= 1.21.11 && < 26.3 {
    /*/^* Stands in for vanilla's glint pipeline while foil is captured, writing each pixel's unscrolled glint UV. ^/
    public static final RenderPipeline CAPTURE = RenderPipeline.builder()
        //? if >= 26.2 {
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        //?} else {
        /^.withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
        .withUniform("Projection", UniformType.UNIFORM_BUFFER)
        .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
        ^///?}
        .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/gui_item_glint_capture"))
        .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint_capture"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/gui_item_glint_capture"))
        .withCull(false)
        //? if >= 26.1 {
        .withDepthStencilState(new DepthStencilState(CompareOp.EQUAL, false))
        //?} else
        //.withDepthTestFunction(DepthTestFunction.EQUAL_DEPTH_TEST).withDepthWrite(false)
        .build();
    *///?}

    private static final class Overlay implements GuiElementRenderState {
        private final BlitRenderState blit;
        private final TextureSetup textures;
        private final TextureAtlasSprite sprite;
        private final /*? if >= 26.4 {*/GuiPipeline/*?} else {*//*RenderPipeline*//*?}*/ pipeline;

        // Without a sprite the glint UVs come from the captured texture, so the vertices only carry the scroll
        Overlay(BlitRenderState blit, TextureSetup textures, TextureAtlasSprite sprite, /*? if >= 26.4 {*/GuiPipeline/*?} else {*//*RenderPipeline*//*?}*/ pipeline) {
            this.blit = blit;
            this.textures = textures;
            this.sprite = sprite;
            this.pipeline = pipeline;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            BlitRenderState b = this.blit;
            TextureAtlasSprite s = this.sprite;
            float tint = b.color() & 0xFFFFFF;
            float su0 = s == null ? 0.0F : s.getU0();
            float sv0 = s == null ? 0.0F : s.getV0();
            float su1 = s == null ? 0.0F : s.getU1();
            float sv1 = s == null ? 0.0F : s.getV1();
            this.vertex(consumer, b.x0(), b.y0(), b.u0(), b.v0(), su0, sv0, tint);
            this.vertex(consumer, b.x0(), b.y1(), b.u0(), b.v1(), su0, sv1, tint);
            this.vertex(consumer, b.x1(), b.y1(), b.u1(), b.v1(), su1, sv1, tint);
            this.vertex(consumer, b.x1(), b.y0(), b.u1(), b.v0(), su1, sv0, tint);
        }

        // One UV slot that holds the glint's, color holds the atlas UV and z holds the tint
        private void vertex(VertexConsumer consumer, float x, float y, float u, float v, float spriteU, float spriteV, float tint) {
            Matrix3x2fc pose = this.blit.pose();
            consumer.addVertex(pose.m00() * x + pose.m10() * y + pose.m20(), pose.m01() * x + pose.m11() * y + pose.m21(), tint)
                .setUv(m00 * spriteU + m10 * spriteV + m30, m01 * spriteU + m11 * spriteV + m31)
                .setColor(pack(u, v));
        }

        @Override
        public /*? if >= 26.4 {*/GuiPipeline/*?} else {*//*RenderPipeline*//*?}*/ pipeline() {
            return this.pipeline;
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
