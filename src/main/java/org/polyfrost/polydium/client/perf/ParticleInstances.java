//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
//? if >= 26.3 {
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.ShaderType;
//?}
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.mixin.client.perf.ParticleBufferBuilderAccessor;
import org.polyfrost.polydium.mixin.client.perf.QuadParticleRenderStateAccessor;
import org.polyfrost.polydium.mixin.client.perf.QuadParticleStorageAccessor;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Draws vanilla particle layers with one vertex record per particle. The vertex shader builds the four corners.
 */
public final class ParticleInstances {
    public static final int STRIDE = 56;
    /** BufferBuilder only accepts a format with a "Position", so the format it gets differs from the pipeline's in that name. */
    public static final VertexFormat FORMAT = format("Position");
    // Under its own name, so the shader can have a Position variable that holds the corner
    private static final String CENTER = "polydium_ParticlePosition";
    private static final VertexFormat PIPELINE_FORMAT = format(CENTER);

    private static final String DEFINE = "POLYDIUM_PARTICLE_INSTANCES";
    private static final String SHADER = "minecraft:shaders/core/particle.vsh";
    private static final String MAIN = "void main() {";
    private static final Pattern ANY_MAIN = Pattern.compile("\\bmain\\s*\\(");
    private static final String LOCATION = "(?:layout\\(location = \\d+\\) )?";
    private static final Pattern INPUTS = Pattern.compile(
        "^(layout\\(location = \\d+\\) )?in vec3 Position;\\R"
            + LOCATION + "in vec2 UV0;\\R"
            + LOCATION + "in vec4 Color;\\R"
            + LOCATION + "in ivec2 UV2;$", Pattern.MULTILINE);
    private static final String[] INSTANCE_INPUTS = {
        "vec3 " + CENTER, "vec4 polydium_ParticleRotation", "float polydium_ParticleSize", "vec4 polydium_ParticleUv", "vec4 Color", "ivec2 UV2"
    };
    //? if >= 26.3 {
    private static final String VERTEX_ID = "gl_VertexIndex";
    //?} else
    /*private static final String VERTEX_ID = "gl_VertexID";*/
    private static final String PLACE_CORNER = """
        vec3 Position;
        vec2 UV0;

        void polydium_placeCorner() {
            int corner = VERTEX_ID & 3;
            float x = corner < 2 ? 1.0 : -1.0;
            float y = corner == 1 || corner == 2 ? 1.0 : -1.0;
            vec4 q = polydium_ParticleRotation;
            vec4 s = q * q;
            float k = 1.0 / (s.x + s.y + s.z + s.w);
            vec3 right = vec3((s.x - s.y - s.z + s.w) * k, 2.0 * (q.x * q.y + q.z * q.w) * k, 2.0 * (q.x * q.z - q.y * q.w) * k);
            vec3 up = vec3(2.0 * (q.x * q.y - q.z * q.w) * k, (s.y - s.x - s.z + s.w) * k, 2.0 * (q.y * q.z + q.x * q.w) * k);
            Position = (right * x + up * y) * polydium_ParticleSize + polydium_ParticlePosition;
            UV0 = vec2(corner < 2 ? polydium_ParticleUv.y : polydium_ParticleUv.x, y > 0.0 ? polydium_ParticleUv.z : polydium_ParticleUv.w);
        }
        """.replace("VERTEX_ID", VERTEX_ID);

    private static final Map<RenderPipeline, RenderPipeline> PIPELINES = new IdentityHashMap<>();
    private static volatile boolean loadedSourcePatched;
    private static boolean ready;

    /** Marks a render state whose buildLayer can write {@link #FORMAT}. */
    public interface Writer {
    }

    private ParticleInstances() {
    }

    private static VertexFormat format(String position) {
        return VertexFormat.builder(1)
            .addAttribute(position, GpuFormat.RGB32_FLOAT)
            .addAttribute("polydium_ParticleRotation", GpuFormat.RGBA32_FLOAT)
            .addAttribute("polydium_ParticleSize", GpuFormat.R32_FLOAT)
            .addAttribute("polydium_ParticleUv", GpuFormat.RGBA32_FLOAT)
            .addAttribute("Color", DefaultVertexFormat.PARTICLE.getElement("Color").format())
            .addAttribute("UV2", DefaultVertexFormat.PARTICLE.getElement("UV2").format())
            .build();
    }

    public static String patchSource(Identifier location, String source) {
        if (!SHADER.equals(location.toString())) {
            return source;
        }
        String patched = patch(source);
        loadedSourcePatched = patched != null;
        return patched == null ? source : patched;
    }

    /** Call when the loaded sources go live: until then the old pipelines still compile from the old sources. */
    public static void sourcesApplied() {
        ready = loadedSourcePatched;
    }

    /** Returns null when a resource pack's shader does not have the vanilla inputs, or reads the vertex index itself. */
    public static String patch(String source) {
        Matcher inputs = INPUTS.matcher(source);
        if (source.contains("gl_VertexI") || source.contains("gl_InstanceI") || !inputs.find()) {
            return null;
        }
        int main = source.indexOf(MAIN, inputs.end());
        // With a second one, such as in a comment, it is unclear which is live
        if (main < 0 || ANY_MAIN.matcher(source).results().count() != 1) {
            return null;
        }
        main += MAIN.length();

        StringBuilder patched = new StringBuilder(source.length() + 2048);
        patched.append(source, 0, inputs.start()).append("#ifdef ").append(DEFINE).append('\n');
        for (int i = 0; i < INSTANCE_INPUTS.length; i++) {
            if (inputs.group(1) != null) {
                patched.append("layout(location = ").append(i).append(") ");
            }
            patched.append("in ").append(INSTANCE_INPUTS[i]).append(";\n");
        }
        return patched.append(PLACE_CORNER)
            .append("#else\n").append(inputs.group()).append("\n#endif")
            .append(source, inputs.end(), main)
            .append("\n#ifdef ").append(DEFINE).append("\n    polydium_placeCorner();\n#endif\n")
            .append(source, main, source.length())
            .toString();
    }

    /** All submits of a group share one draw per layer, so every one of them must be able to write instances. */
    public static boolean usable(SingleQuadParticle.Layer layer, List<QuadParticleFeatureRenderer.Submit> submits) {
        if (!ready || !Layers.VANILLA.contains(layer) || IrisShaders.packInUse() || !ParticleQuadSupport.canWriteDirect(BufferBuilder.class)) {
            return false;
        }
        for (int i = 0; i < submits.size(); i++) {
            QuadParticleRenderState particles = submits.get(i).particles();
            if (particles.getClass() != QuadParticleRenderState.class || !(particles instanceof Writer)) {
                return false;
            }
            Object storage = ((QuadParticleRenderStateAccessor) particles).polydium$layers().get(layer);
            if (storage != null && !ParticleQuadSupport.canBatch(QuadParticleRenderState.class, storage.getClass())) {
                return false;
            }
        }
        return true;
    }

    public static void append(ParticleBufferBuilderAccessor target, QuadParticleStorageAccessor stored) {
        int count = stored.polydium$particleCount();
        if (count <= 0) {
            return;
        }
        int bytes = count * STRIDE;
        long pointer = target.polydium$buffer().reserve(bytes);
        write(stored.polydium$floatValues(), stored.polydium$intValues(), count, pointer);
        // Counted as four vertices each, so the shared quad index buffer and the draw's index count stay those of quads
        target.polydium$setVertices(target.polydium$vertices() + count * 4);
        target.polydium$setVertexPointer(pointer + bytes - STRIDE);
        target.polydium$setElementsToFill(0);
    }

    public static void write(float[] floats, int[] ints, int count, long pointer) {
        for (int particle = 0; particle < count; particle++) {
            int f = particle * 12;
            for (int i = 0; i < 12; i++) {
                MemoryUtil.memPutFloat(pointer + i * 4L, floats[f + i]);
            }
            MemoryUtil.memPutInt(pointer + 48, ARGB.toABGR(ints[particle * 2]));
            MemoryUtil.memPutInt(pointer + 52, ints[particle * 2 + 1]);
            pointer += STRIDE;
        }
    }

    public static RenderPipeline pipeline(RenderPipeline source) {
        return PIPELINES.computeIfAbsent(source, ParticleInstances::copy);
    }

    private static RenderPipeline copy(RenderPipeline source) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
            .withLocation(source.getLocation().withSuffix("_polydium_instances"))
            .withShaderDefine(DEFINE)
            .withVertexBinding(0, PIPELINE_FORMAT)
            .withPrimitiveTopology(source.getPrimitiveTopology())
            .withPolygonMode(source.getPolygonMode())
            .withCull(source.isCull())
            .withDepthStencilState(Optional.ofNullable(source.getDepthStencilState()));
        source.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        source.getShaderDefines().flags().forEach(builder::withShaderDefine);
        source.getShaderDefines().values().forEach((name, value) -> {
            if (value.indexOf('.') >= 0) {
                builder.withShaderDefine(name, Float.parseFloat(value));
            } else {
                builder.withShaderDefine(name, Integer.parseInt(value));
            }
        });
        //? if >= 26.3 {
        builder.withVertexShader(source.getShaders().get(ShaderType.VERTEX))
            .withFragmentShader(source.getShaders().get(ShaderType.FRAGMENT))
            .withPushConstantSize(source.pushConstantSize());
        List<ColorTargetState> targets = source.getColorTargetStates();
        for (int i = 0; i < targets.size(); i++) {
            if (targets.get(i) == null) {
                builder.withUnusedColorTargetState(i);
            } else {
                builder.withColorTargetState(i, targets.get(i));
            }
        }
        //?} else {
        /*builder.withVertexShader(source.getVertexShader())
            .withFragmentShader(source.getFragmentShader())
            .withColorTargetState(source.getColorTargetState());
        *///?}
        return builder.build();
    }

    private static final class Layers {
        static final List<SingleQuadParticle.Layer> VANILLA = List.of(
            SingleQuadParticle.Layer.OPAQUE_TERRAIN, SingleQuadParticle.Layer.TRANSLUCENT_TERRAIN,
            SingleQuadParticle.Layer.OPAQUE_ITEMS, SingleQuadParticle.Layer.TRANSLUCENT_ITEMS,
            SingleQuadParticle.Layer.OPAQUE, SingleQuadParticle.Layer.TRANSLUCENT);
    }
}
//?}
