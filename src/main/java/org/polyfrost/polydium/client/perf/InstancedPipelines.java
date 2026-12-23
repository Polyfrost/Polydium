//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
//? if >= 26.3 {
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
//?} else
//import com.mojang.blaze3d.shaders.UniformType;
//? if >= 26.4
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
//? if >= 26.4 {
import org.polyfrost.polydium.mixin.client.perf.RenderSetupOitAccessor;
import org.polyfrost.polydium.mixin.client.perf.RenderTypeSetupAccessor;
//?}

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

// Copies of vanilla's opaque entity pipelines that take a model's parts from a buffer of matrices
public final class InstancedPipelines {
    public static final String PARTS = "ModelParts";
    public static final int INSTANCE_BYTES = 16;

    static final Identifier VANILLA_SHADER = Identifier.withDefaultNamespace("core/entity");
    //~ if < 26.3 '"core/entity_instanced"' -> '"core/entity_instanced_legacy"' {
    static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("polydium", "core/entity_instanced");
    //~}

    static final VertexFormat MODEL_FORMAT = VertexFormat.builder(0)
        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
        .addAttribute("UV0", GpuFormat.RG32_FLOAT)
        .addAttribute("Normal", GpuFormat.RGBA8_SNORM)
        .addAttribute("Part", GpuFormat.R32_SINT)
        .build();
    static final VertexFormat INSTANCE_FORMAT = VertexFormat.builder(1)
        .addAttribute("Color", GpuFormat.RGBA8_UNORM)
        .addAttribute("UV1", GpuFormat.RG16_SINT)
        .addAttribute("UV2", GpuFormat.RG16_SINT)
        .addAttribute("FirstPart", GpuFormat.R32_SINT)
        .build();

    static final String CUTOUT = "ALPHA_CUTOUT";
    private static final Set<String> KNOWN_FLAGS = Set.of("NO_OVERLAY", "PER_FACE_LIGHTING", "NO_CARDINAL_LIGHTING");
    private static final BindGroupLayout PARTS_LAYOUT = BindGroupLayout.builder().withUniform(PARTS, UniformType.TEXEL_BUFFER, GpuFormat.RGBA32_FLOAT).build();
    private static final Map<RenderPipeline, RenderPipeline> COPIES = new IdentityHashMap<>();

    private InstancedPipelines() {
    }

    public static RenderPipeline pipelineOf(RenderType type) {
        //? if >= 26.4 {
        return ((RenderSetupOitAccessor) (Object) ((RenderTypeSetupAccessor) type).polydium$state()).polydium$pipelineProvider().apply(null);
        //?} else
        //return type.pipeline();
    }

    // Vanilla's entity shader with nothing the instanced one doesn't know, opaque, and with the usual depth test
    public static boolean supports(RenderPipeline pipeline) {
        if (pipeline == null || !usesEntityShader(pipeline) || pipeline.getPrimitiveTopology() != PrimitiveTopology.QUADS
                || !DepthStencilState.DEFAULT.equals(pipeline.getDepthStencilState()) || !takesOnlyEntityVertices(pipeline)) {
            return false;
        }
        for (ColorTargetState target : pipeline.getColorTargetStates()) {
            if (target == null || target.blendFunction().isPresent()) {
                return false;
            }
        }
        ShaderDefines defines = pipeline.getShaderDefines();
        return KNOWN_FLAGS.containsAll(defines.flags()) && Set.of(CUTOUT).containsAll(defines.values().keySet());
    }

    private static boolean usesEntityShader(RenderPipeline pipeline) {
        //? if >= 26.3 {
        return VANILLA_SHADER.equals(pipeline.getShaders().get(ShaderType.VERTEX)) && VANILLA_SHADER.equals(pipeline.getShaders().get(ShaderType.FRAGMENT));
        //?} else
        //return VANILLA_SHADER.equals(pipeline.getVertexShader()) && VANILLA_SHADER.equals(pipeline.getFragmentShader());
    }

    private static boolean takesOnlyEntityVertices(RenderPipeline pipeline) {
        int slot = 0;
        for (VertexFormat format : pipeline.getVertexFormatBindings()) {
            if (slot++ == 0 ? format != DefaultVertexFormat.ENTITY : format != null) {
                return false;
            }
        }
        return slot > 0;
    }

    public static RenderPipeline instanced(RenderPipeline pipeline) {
        return COPIES.computeIfAbsent(pipeline, InstancedPipelines::copy);
    }

    static RenderPipeline copy(RenderPipeline pipeline) {
        return stateOf(pipeline, pipeline.getLocation().getPath() + "_instanced", VERTEX_SHADER, VANILLA_SHADER)
            .withVertexBinding(0, MODEL_FORMAT)
            .withVertexBinding(1, INSTANCE_FORMAT)
            .withBindGroupLayout(PARTS_LAYOUT)
            .build();
    }

    // Everything of a pipeline but its name, shaders and vertices
    static RenderPipeline.Builder stateOf(RenderPipeline pipeline, String name, Identifier vertexShader, Identifier fragmentShader) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("polydium", name))
            .withVertexShader(vertexShader)
            .withFragmentShader(fragmentShader)
            .withPrimitiveTopology(pipeline.getPrimitiveTopology())
            .withPolygonMode(pipeline.getPolygonMode())
            .withCull(pipeline.isCull())
            .withDepthStencilState(pipeline.getDepthStencilState());
        for (BindGroupLayout layout : pipeline.getBindGroupLayouts()) {
            builder.withBindGroupLayout(layout);
        }
        int slot = 0;
        for (ColorTargetState target : pipeline.getColorTargetStates()) {
            builder.withColorTargetState(slot++, target);
        }
        for (String flag : pipeline.getShaderDefines().flags()) {
            builder.withShaderDefine(flag);
        }
        String cutout = pipeline.getShaderDefines().values().get(CUTOUT);
        if (cutout != null) {
            builder.withShaderDefine(CUTOUT, Float.parseFloat(cutout));
        }
        return builder;
    }

    static boolean compiles(RenderPipeline pipeline) {
        //? if >= 26.4 {
        return RenderSystem.getCompiledPipelineNullable(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0)) != null;
        //?} else if >= 26.3 {
        /*return RenderSystem.getCompiledPipelineNullable(pipeline) != null;
        *///?} else
        //return RenderSystem.getDevice().precompilePipeline(pipeline).isValid();
    }
}
//?}
