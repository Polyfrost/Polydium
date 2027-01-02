//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.pipeline.BindGroupLayout
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import java.util.IdentityHashMap
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
//? if >= 26.3 {
import com.mojang.renderpearl.api.pipeline.ShaderType
import com.mojang.renderpearl.api.pipeline.UniformType
//?} else
//import com.mojang.blaze3d.shaders.UniformType
//? if >= 26.4
import net.minecraft.client.renderer.RenderPassLayouts

// Copies of vanilla's opaque entity pipelines that take a model's parts from a buffer of matrices
object InstancedPipelines {
    const val PARTS = "ModelParts"
    const val INSTANCE_BYTES = 16

    @JvmField internal val VANILLA_SHADER: Identifier = Identifier.withDefaultNamespace("core/entity")

    //~ if < 26.3 '"core/entity_instanced"' -> '"core/entity_instanced_legacy"' {
    @JvmField internal val VERTEX_SHADER: Identifier = Identifier.fromNamespaceAndPath("polydium", "core/entity_instanced")
    //~}

    @JvmField internal val MODEL_FORMAT: VertexFormat = VertexFormat.builder(0)
        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
        .addAttribute("UV0", GpuFormat.RG32_FLOAT)
        .addAttribute("Normal", GpuFormat.RGBA8_SNORM)
        .addAttribute("Part", GpuFormat.R32_SINT)
        .build()

    @JvmField internal val INSTANCE_FORMAT: VertexFormat = VertexFormat.builder(1)
        .addAttribute("Color", GpuFormat.RGBA8_UNORM)
        .addAttribute("UV1", GpuFormat.RG16_SINT)
        .addAttribute("UV2", GpuFormat.RG16_SINT)
        .addAttribute("FirstPart", GpuFormat.R32_SINT)
        .build()

    private const val CUTOUT = "ALPHA_CUTOUT"
    private val KNOWN_FLAGS = setOf("NO_OVERLAY", "PER_FACE_LIGHTING", "NO_CARDINAL_LIGHTING")
    private val PARTS_LAYOUT = BindGroupLayout.builder().withUniform(PARTS, UniformType.TEXEL_BUFFER, GpuFormat.RGBA32_FLOAT).build()
    private val COPIES = IdentityHashMap<RenderPipeline, RenderPipeline>()

    fun pipelineOf(type: RenderType): RenderPipeline? {
        //? if >= 26.4 {
        return type.state.pipelineProvider.apply(null)
        //?} else
        //return type.pipeline()
    }

    // Vanilla's entity shader with nothing the instanced one doesn't know, opaque, and with the usual depth test
    fun supports(pipeline: RenderPipeline?): Boolean {
        if (pipeline == null || !usesEntityShader(pipeline) || pipeline.primitiveTopology != PrimitiveTopology.QUADS
            || DepthStencilState.DEFAULT != pipeline.depthStencilState || !takesOnlyEntityVertices(pipeline)) {
            return false
        }
        for (target in pipeline.colorTargetStates) {
            if (target == null || target.blendFunction().isPresent) {
                return false
            }
        }
        val defines = pipeline.shaderDefines
        return KNOWN_FLAGS.containsAll(defines.flags()) && defines.values().keys.all { it == CUTOUT }
    }

    private fun usesEntityShader(pipeline: RenderPipeline): Boolean {
        //? if >= 26.3 {
        return VANILLA_SHADER == pipeline.shaders[ShaderType.VERTEX] && VANILLA_SHADER == pipeline.shaders[ShaderType.FRAGMENT]
        //?} else
        //return VANILLA_SHADER == pipeline.vertexShader && VANILLA_SHADER == pipeline.fragmentShader
    }

    private fun takesOnlyEntityVertices(pipeline: RenderPipeline): Boolean {
        var slot = 0
        for (format in pipeline.vertexFormatBindings) {
            if (if (slot++ == 0) format !== DefaultVertexFormat.ENTITY else format != null) {
                return false
            }
        }
        return slot > 0
    }

    fun instanced(pipeline: RenderPipeline): RenderPipeline = COPIES.computeIfAbsent(pipeline) { copy(it) }

    fun isCopy(pipeline: RenderPipeline): Boolean = COPIES.containsValue(pipeline)

    private fun copy(pipeline: RenderPipeline): RenderPipeline {
        val builder = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "${pipeline.location.path}_instanced"))
            .withVertexShader(VERTEX_SHADER)
            .withFragmentShader(VANILLA_SHADER)
            .withVertexBinding(0, MODEL_FORMAT)
            .withVertexBinding(1, INSTANCE_FORMAT)
            .withPrimitiveTopology(pipeline.primitiveTopology)
            .withPolygonMode(pipeline.polygonMode)
            .withCull(pipeline.isCull)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .withBindGroupLayout(PARTS_LAYOUT)
        for (layout in pipeline.bindGroupLayouts) {
            builder.withBindGroupLayout(layout)
        }
        var slot = 0
        for (target in pipeline.colorTargetStates) {
            if (target != null) {
                builder.withColorTargetState(slot, target)
            }
            slot++
        }
        for (flag in pipeline.shaderDefines.flags()) {
            builder.withShaderDefine(flag)
        }
        val cutout = pipeline.shaderDefines.values()[CUTOUT]
        if (cutout != null) {
            builder.withShaderDefine(CUTOUT, cutout.toFloat())
        }
        return builder.build()
    }

    internal fun compiles(pipeline: RenderPipeline): Boolean {
        //? if >= 26.4 {
        return RenderSystem.getCompiledPipelineNullable(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0)) != null
        //?} else if >= 26.3 {
        /*return RenderSystem.getCompiledPipelineNullable(pipeline) != null
        *///?} else
        //return RenderSystem.getDevice().precompilePipeline(pipeline).isValid
    }
}
//?}
