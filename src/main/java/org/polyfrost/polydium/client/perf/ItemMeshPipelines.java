//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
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
//?} else {
/*import com.mojang.blaze3d.shaders.UniformType;
import net.minecraft.client.renderer.RenderPipelines;
*///?}
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.resources.Identifier;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

// Copies of vanilla's opaque item pipelines that take no vertices: the shader looks its quad up in the meshes
final class ItemMeshPipelines {
    static final String QUADS = "ItemQuads";

    static final Identifier VANILLA_SHADER = Identifier.withDefaultNamespace("core/item");
    //~ if < 26.3 '"core/item_mesh"' -> '"core/item_mesh_legacy"' {
    static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath("polydium", "core/item_mesh");
    //~}

    static final VertexFormat RECORD_FORMAT = VertexFormat.builder(1)
        .addAttribute("RowX", GpuFormat.RGBA32_FLOAT)
        .addAttribute("RowY", GpuFormat.RGBA32_FLOAT)
        .addAttribute("RowZ", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Tint0", GpuFormat.RGBA8_UNORM)
        .addAttribute("Tint1", GpuFormat.RGBA8_UNORM)
        .addAttribute("Tint2", GpuFormat.RGBA8_UNORM)
        .addAttribute("Tint3", GpuFormat.RGBA8_UNORM)
        .addAttribute("UV1", GpuFormat.RG16_SINT)
        .addAttribute("UV2", GpuFormat.RG16_SINT)
        .addAttribute("Quads", GpuFormat.RG32_SINT)
        .build();

    private static final Set<String> KNOWN_FLAGS = Set.of(/*? if >= 26.3 {*/"GLINT"/*?}*/);
    private static final BindGroupLayout QUADS_LAYOUT = BindGroupLayout.builder().withUniform(QUADS, UniformType.TEXEL_BUFFER, GpuFormat.RGBA32_SINT).build();
    private static final Map<RenderPipeline, RenderPipeline> COPIES = new IdentityHashMap<>();

    private ItemMeshPipelines() {
    }

    // Vanilla's item shader with nothing the mesh shader doesn't know, opaque, and with the usual depth test
    static boolean supports(RenderPipeline pipeline) {
        //? if < 26.3 {
        /*if (pipeline == RenderPipelines.GLINT) {
            return true;
        }
        *///?}
        if (pipeline == null || !usesItemShader(pipeline) || pipeline.getPrimitiveTopology() != PrimitiveTopology.QUADS
                || !DepthStencilState.DEFAULT.equals(pipeline.getDepthStencilState()) || !takesOnlyItemVertices(pipeline)) {
            return false;
        }
        for (ColorTargetState target : pipeline.getColorTargetStates()) {
            if (target == null || target.blendFunction().isPresent()) {
                return false;
            }
        }
        ShaderDefines defines = pipeline.getShaderDefines();
        return KNOWN_FLAGS.containsAll(defines.flags()) && Set.of(InstancedPipelines.CUTOUT).containsAll(defines.values().keySet());
    }

    private static boolean usesItemShader(RenderPipeline pipeline) {
        //? if >= 26.3 {
        return VANILLA_SHADER.equals(pipeline.getShaders().get(ShaderType.VERTEX)) && VANILLA_SHADER.equals(pipeline.getShaders().get(ShaderType.FRAGMENT));
        //?} else
        //return VANILLA_SHADER.equals(pipeline.getVertexShader()) && VANILLA_SHADER.equals(pipeline.getFragmentShader());
    }

    private static boolean takesOnlyItemVertices(RenderPipeline pipeline) {
        int slot = 0;
        for (VertexFormat format : pipeline.getVertexFormatBindings()) {
            if (slot++ == 0 ? format != DefaultVertexFormat.ENTITY : format != null) {
                return false;
            }
        }
        return slot > 0;
    }

    static RenderPipeline meshed(RenderPipeline pipeline) {
        return COPIES.computeIfAbsent(pipeline, ItemMeshPipelines::copy);
    }

    static RenderPipeline copy(RenderPipeline pipeline) {
        // Vanilla has the same name for the plain and the enchanted one
        String name = pipeline.getLocation().getPath() + (pipeline.getShaderDefines().flags().contains("GLINT") ? "_glint_mesh" : "_mesh");
        //? if >= 26.3 {
        RenderPipeline.Builder builder = InstancedPipelines.stateOf(pipeline, name, VERTEX_SHADER, VANILLA_SHADER);
        //?} else {
        /*RenderPipeline.Builder builder = InstancedPipelines.stateOf(pipeline, name, VERTEX_SHADER, pipeline.getFragmentShader());
        if (pipeline == RenderPipelines.GLINT) {
            builder.withShaderDefine("ONLY_GLINT");
        }
        *///?}
        return builder.withVertexBinding(0, RECORD_FORMAT).withBindGroupLayout(QUADS_LAYOUT).build();
    }
}
//?}
