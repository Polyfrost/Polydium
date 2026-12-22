package org.polyfrost.polydium.client.perf;

//? if >= 1.21.10 {
//? if < 26.4
//import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
//? if >= 26.2
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.Font;
//? if >= 26.4
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
//? if >= 26.2
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

import java.lang.reflect.Method;
import java.nio.IntBuffer;
import java.util.ArrayList;

/**
 * Vertices of repeated world text before the pose is applied. Render thread only.
 */
public final class WorldTextBlocks {
    private static final String SODIUM_MIXINS = "net.caffeinemc.mods.sodium.";
    private static final String SCIOPHOBIA_MIXINS = "dev.microcontrollers.sciophobia.";

    private static final int MAX_INTS = 1 << 20;
    private static final int DROP_INTERVAL = 600;
    // Mods can change how a glyph draws from their config at any time
    private static final int REFRESH_INTERVAL = 64;

    private static final int UNLIT = -1;
    private static final int UNKNOWN_FORMAT = -2;

    private static final Object SEEN = new Object();
    private static final Object UNSUPPORTED = new Object();
    private static final Matrix4f IDENTITY = new Matrix4f();
    private static final Font.DisplayMode[] MODES = Font.DisplayMode.values();

    private static final ClassValue<Boolean> KNOWN = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return type.getNestHost() == BakedSheetGlyph.class && unmodified(type) && unmodified(BakedSheetGlyph.class);
        }
    };

    private static final ArrayList<Run> captured = new ArrayList<>();
    private static int capturedInts;
    private static long lastDrop = -DROP_INTERVAL;
    private static int generation;
    private static ByteBufferBuilder scratch;
    private static Class<?> visitorType;
    private static boolean unavailable;

    private WorldTextBlocks() {
    }

    public interface Holder {
        Object polydium$textBlocks();

        void polydium$setTextBlocks(Object blocks);
    }

    /**
     * @return false when the caller must visit the text itself
     */
    public static boolean draw(Font.PreparedText text, Font.GlyphVisitor visitor) {
        if (unavailable || !(text instanceof Holder holder) || !RenderSystem.isOnRenderThread() || !vanilla(visitor) || IrisShaders.packInUse()) {
            return false;
        }
        Object state = holder.polydium$textBlocks();
        if (state == null) {
            holder.polydium$setTextBlocks(SEEN);
            return false;
        }
        if (state == SEEN) {
            state = split(text);
            holder.polydium$setTextBlocks(state);
        }
        if (state == UNSUPPORTED) {
            return false;
        }
        int current = FontGeneration.get();
        if (current != generation) {
            generation = current;
            clear();
        }
        for (Run run : (Run[]) state) {
            visitor.acceptEffect(run);
        }
        return true;
    }

    // A mod's own visitor can depend on seeing every glyph
    private static boolean vanilla(Font.GlyphVisitor visitor) {
        Class<?> type = visitor.getClass();
        if (type != visitorType) {
            if (type.getNestHost() != /*? if >= 26.2 {*/TextFeatureRenderer/*?} else {*//*Font*//*?}*/.class) {
                return false;
            }
            visitorType = type;
        }
        return true;
    }

    public static void clear() {
        for (Run run : captured) {
            run.block = null;
            run.format = null;
        }
        captured.clear();
        capturedInts = 0;
    }

    public static void write(int[] block, int stride, int lightOffset, Matrix4fc pose, int light, long pointer) {
        float m00 = pose.m00(), m01 = pose.m01(), m02 = pose.m02();
        float m10 = pose.m10(), m11 = pose.m11(), m12 = pose.m12();
        float m20 = pose.m20(), m21 = pose.m21(), m22 = pose.m22();
        float m30 = pose.m30(), m31 = pose.m31(), m32 = pose.m32();
        int ints = stride >> 2;
        for (int vertex = 0; vertex < block.length; vertex += ints) {
            float x = Float.intBitsToFloat(block[vertex]);
            float y = Float.intBitsToFloat(block[vertex + 1]);
            float z = Float.intBitsToFloat(block[vertex + 2]);
            MemoryUtil.memPutFloat(pointer, m00 * x + (m10 * y + (m20 * z + m30)));
            MemoryUtil.memPutFloat(pointer + 4L, m01 * x + (m11 * y + (m21 * z + m31)));
            MemoryUtil.memPutFloat(pointer + 8L, m02 * x + (m12 * y + (m22 * z + m32)));
            for (int i = 3; i < ints; i++) {
                MemoryUtil.memPutInt(pointer + ((long) i << 2), block[vertex + i]);
            }
            if (lightOffset >= 0) {
                MemoryUtil.memPutInt(pointer + lightOffset, light);
            }
            pointer += stride;
        }
    }

    private static Object split(Font.PreparedText text) {
        Collector collector = new Collector();
        text.visit(collector);
        ArrayList<TextRenderable> glyphs = collector.glyphs;
        ArrayList<Run> runs = new ArrayList<>();
        int start = 0;
        for (int i = 0, size = glyphs.size(); i < size; i++) {
            if (!KNOWN.get(glyphs.get(i).getClass())) {
                return UNSUPPORTED;
            }
            if (i + 1 == size || !sameRenderTypes(glyphs.get(start), glyphs.get(i + 1))) {
                runs.add(new Run(glyphs.subList(start, i + 1).toArray(new TextRenderable[0])));
                start = i + 1;
            }
        }
        return runs.toArray(new Run[0]);
    }

    private static boolean sameRenderTypes(TextRenderable first, TextRenderable second) {
        for (Font.DisplayMode mode : MODES) {
            if (first.renderType(mode) != second.renderType(mode)) {
                return false;
            }
        }
        return true;
    }

    private static boolean unmodified(Class<?> type) {
        try {
            for (Method method : type.getDeclaredMethods()) {
                MixinMerged merged = method.getAnnotation(MixinMerged.class);
                if (merged != null && !merged.mixin().startsWith(SODIUM_MIXINS) && !merged.mixin().startsWith(SCIOPHOBIA_MIXINS)
                        && !DirectVertexBuffers.harmless(merged.mixin(), method)) {
                    return false;
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static int lightOffset(VertexFormat format) {
        if (format == DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP) {
            return 24;
        }
        //? if >= 26.2 {
        if (format == DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR) {
            return 20;
        }
        //?}
        return format == DefaultVertexFormat.POSITION_TEX_COLOR ? UNLIT : UNKNOWN_FORMAT;
    }

    private static final class Collector implements Font.GlyphVisitor {
        private final ArrayList<TextRenderable> glyphs = new ArrayList<>();

        //? if >= 26.2 {
        @Override
        public void acceptRenderable(TextRenderable glyph) {
            this.glyphs.add(glyph);
        }
        //?} else {
        /*@Override
        public void acceptGlyph(TextRenderable.Styled glyph) {
            this.glyphs.add(glyph);
        }

        @Override
        public void acceptEffect(TextRenderable effect) {
            this.glyphs.add(effect);
        }
        *///?}
    }

    private static final class Run implements TextRenderable {
        private final TextRenderable[] glyphs;
        private int[] block;
        private VertexFormat format;
        private long capturedFrame;

        private Run(TextRenderable[] glyphs) {
            this.glyphs = glyphs;
        }

        @Override
        public void render(/*? if >= 26.1 {*/Matrix4fc/*?} else {*//*Matrix4f*//*?}*/ pose, VertexConsumer buffer, int light, boolean flat) {
            if (flat || !this.writeBlock(pose, buffer, light)) {
                for (TextRenderable glyph : this.glyphs) {
                    glyph.render(pose, buffer, light, flat);
                }
            }
        }

        private boolean writeBlock(Matrix4fc pose, VertexConsumer buffer, int light) {
            if (buffer.getClass() != BufferBuilder.class) {
                return false;
            }
            VertexFormat target = DirectVertexBuffers.formatOf(buffer);
            int lightOffset = lightOffset(target);
            if (lightOffset == UNKNOWN_FORMAT) {
                return false;
            }
            if ((this.block == null || PerfClock.frame - this.capturedFrame >= REFRESH_INTERVAL) && !this.capture(target)) {
                return false;
            }
            if (this.format != target) {
                return false;
            }
            int stride = target.getVertexSize();
            int vertices = this.block.length / (stride >> 2);
            if (vertices == 0) {
                return true;
            }
            long pointer = DirectVertexBuffers.reserve(buffer, target, stride, vertices);
            if (pointer == 0L) {
                unavailable = true;
                clear();
                return false;
            }
            write(this.block, stride, lightOffset, pose, light, pointer);
            return true;
        }

        private boolean capture(VertexFormat target) {
            if (this.block == null && capturedInts >= MAX_INTS) {
                if (PerfClock.frame - lastDrop < DROP_INTERVAL) {
                    return false;
                }
                lastDrop = PerfClock.frame;
                clear();
            }
            if (scratch == null) {
                scratch = new ByteBufferBuilder(4096);
            }
            BufferBuilder builder = new BufferBuilder(scratch, /*? if >= 26.2 {*/PrimitiveTopology/*?} else {*//*VertexFormat.Mode*//*?}*/.QUADS, target);
            if (DirectVertexBuffers.formatOf(builder) != target) {
                return false;
            }
            for (TextRenderable glyph : this.glyphs) {
                glyph.render(IDENTITY, builder, 0, false);
            }
            int previous = this.block == null ? 0 : this.block.length;
            try (MeshData mesh = builder.build()) {
                IntBuffer source = mesh == null ? IntBuffer.allocate(0) : mesh.vertexBuffer().asIntBuffer();
                if (this.block == null) {
                    captured.add(this);
                }
                if (this.block == null || previous != source.remaining()) {
                    this.block = new int[source.remaining()];
                }
                source.get(this.block);
            }
            capturedInts += this.block.length - previous;
            this.format = target;
            // Spreads the refreshes over many frames
            this.capturedFrame = PerfClock.frame - (captured.size() & 31);
            return true;
        }

        @Override
        public RenderType renderType(Font.DisplayMode mode) {
            return this.glyphs[0].renderType(mode);
        }

        @Override
        public GpuTextureView textureView() {
            return this.glyphs[0].textureView();
        }

        @Override
        public /*? if >= 26.4 {*/GuiPipeline/*?} else {*//*RenderPipeline*//*?}*/ guiPipeline() {
            return this.glyphs[0].guiPipeline();
        }

        @Override
        public float left() {
            float left = Float.POSITIVE_INFINITY;
            for (TextRenderable glyph : this.glyphs) {
                left = Math.min(left, glyph.left());
            }
            return left;
        }

        @Override
        public float top() {
            float top = Float.POSITIVE_INFINITY;
            for (TextRenderable glyph : this.glyphs) {
                top = Math.min(top, glyph.top());
            }
            return top;
        }

        @Override
        public float right() {
            float right = Float.NEGATIVE_INFINITY;
            for (TextRenderable glyph : this.glyphs) {
                right = Math.max(right, glyph.right());
            }
            return right;
        }

        @Override
        public float bottom() {
            float bottom = Float.NEGATIVE_INFINITY;
            for (TextRenderable glyph : this.glyphs) {
                bottom = Math.max(bottom, glyph.bottom());
            }
            return bottom;
        }
    }
}
//?}
