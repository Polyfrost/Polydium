package org.polyfrost.polydium.vulkan.glsl

import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.preprocessor.GlslPreprocessor
import com.mojang.renderpearl.api.pipeline.ShaderType
import net.minecraft.client.renderer.ShaderDefines
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.shaderc.Shaderc
import org.polyfrost.polydium.client.ReservedWordRetry
import org.polyfrost.polydium.client.perf.SpirvCache
import org.polyfrost.polydium.vulkan.VulkanBindGroupLayout
import org.polyfrost.polydium.vulkan.VulkanConst
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.compat.GpuFormat

import java.nio.ByteBuffer
import java.nio.file.Path
import java.util.Optional
import java.util.function.LongUnaryOperator
import java.util.regex.Pattern

class GlslCompiler : AutoCloseable {
    private val shaderCompiler = Shaderc.shaderc_compiler_initialize()
    private val shaderOptions = Shaderc.shaderc_compile_options_initialize()
    private val drawParameterOptions: Long
    private val globalDefines: ShaderDefines

    init {
        Shaderc.shaderc_compile_options_set_target_env(this.shaderOptions, 0, 4202496)
        Shaderc.shaderc_compile_options_set_auto_bind_uniforms(this.shaderOptions, true)
        Shaderc.shaderc_compile_options_set_auto_map_locations(this.shaderOptions, true)
        Shaderc.shaderc_compile_options_set_generate_debug_info(this.shaderOptions)
        Shaderc.shaderc_compile_options_set_optimization_level(this.shaderOptions, 0)
        // for Vulkan, shaderc only has the built-ins of GL_ARB_shader_draw_parameters from GLSL 440 on
        this.drawParameterOptions = Shaderc.shaderc_compile_options_clone(this.shaderOptions)
        Shaderc.shaderc_compile_options_set_forced_version_profile(this.drawParameterOptions, 440, Shaderc.shaderc_profile_core)
        this.globalDefines = ShaderDefines.builder().define("gl_VertexID", "gl_VertexIndex").define("gl_InstanceID", "gl_InstanceIndex").build()
    }

    fun createIntermediary(filename: String, initialSource: String, type: ShaderType): IntermediaryShaderModule {
        var source = initialSource
        val vertex = type == ShaderType.VERTEX
        source = GlslRelaxer.relax(source)
        //? if < 26.1 {
        /*if (vertex) {
            source = GlslDepthRemap.glToVulkanDepth(source)
        }
        *///?}
        source = GlslPreprocessor.injectDefines(source, this.globalDefines)
        val cacheFile = SpirvCache.file(filename, source, type)
        val cached = if (cacheFile == null) null else SpirvCache.read(cacheFile)
        if (cached != null) {
            try {
                return IntermediaryShaderModule.createFromSpirv(filename, cached, vertex)
            } catch (ignored: ShaderCompileException) {
                MemoryUtil.memFree(cached)
            }
        }
        val shaderType = if (type == ShaderType.FRAGMENT) 1 else 0
        val sourceBuffer = MemoryUtil.memUTF8(source, false)
        val filenameBuffer = MemoryUtil.memUTF8(filename)
        val entrypointBuffer = MemoryUtil.memUTF8("main")
        val compiler = LongUnaryOperator { options -> Shaderc.shaderc_compile_into_spv(this.shaderCompiler, sourceBuffer, shaderType, filenameBuffer, entrypointBuffer, options) }
        var result = ReservedWordRetry.compile(this.shaderOptions, compiler)
        if (MISSING_DRAW_PARAMETER.matcher(Shaderc.shaderc_result_get_error_message(result).orEmpty()).find()) {
            Shaderc.shaderc_result_release(result)
            result = ReservedWordRetry.compile(this.drawParameterOptions, compiler)
        }

        val var13: IntermediaryShaderModule
        try {
            val status = Shaderc.shaderc_result_get_compilation_status(result)
            if (status != 0) {
                throw ShaderCompileException("Couldn't parse GLSL: ${Shaderc.shaderc_result_get_error_message(result)}")
            }

            val spirv = Shaderc.shaderc_result_get_bytes(result) ?: throw ShaderCompileException("Shader compiled to nothing")
            val copy = MemoryUtil.memCalloc(spirv.remaining())
            MemoryUtil.memCopy(spirv, copy)
            if (cacheFile != null) {
                SpirvCache.write(cacheFile, copy)
            }
            var13 = IntermediaryShaderModule.createFromSpirv(filename, copy, vertex)
        } finally {
            Shaderc.shaderc_result_release(result)
            MemoryUtil.memFree(entrypointBuffer)
            MemoryUtil.memFree(filenameBuffer)
            MemoryUtil.memFree(sourceBuffer)
        }

        return var13
    }

    fun compile(
        device: VulkanDevice, pipeline: RenderPipeline, vertex: IntermediaryShaderModule, fragment: IntermediaryShaderModule
    ): CompiledModules {
        val pipelineName = pipeline.location.toString()
        val entries = ArrayList<VulkanBindGroupLayout.Entry>()
        addToBindGroup(entries, vertex, pipeline)
        addToBindGroup(entries, fragment, pipeline)
        val vertexOutputNames = ArrayList<String>()

        for (output in vertex.outputs) {
            vertexOutputNames.add(output.name)
        }

        val vertexInputNames = ArrayList<String>()

        vertexInputNames.addAll(pipeline.vertexFormat.elementAttributeNames)

        vertex.rebind(vertexInputNames, entries, false)
        fragment.rebind(vertexOutputNames, entries, true)
        val vertexId = vertex.createVulkanShaderModule(device)
        val fragmentId = fragment.createVulkanShaderModule(device)
        val layout = VulkanBindGroupLayout.create(device, entries, pipelineName)
        val inputTypes = HashMap<String, Int>()
        for (input in vertex.inputs) inputTypes.put(input.name, input.baseType)
        return CompiledModules(vertexId, fragmentId, layout, inputTypes)
    }

    override fun close() {
        Shaderc.shaderc_compile_options_release(this.drawParameterOptions)
        Shaderc.shaderc_compile_options_release(this.shaderOptions)
        Shaderc.shaderc_compiler_release(this.shaderCompiler)
    }

    @JvmRecord data class CompiledModules(val vertex: Long, val fragment: Long, val layout: VulkanBindGroupLayout, val inputTypes: Map<String, Int>)

    private fun addToBindGroup(entries: MutableList<VulkanBindGroupLayout.Entry>, shader: IntermediaryShaderModule, pipeline: RenderPipeline) {
        for (buffer in shader.uniformBuffers) {
            val name = buffer.name
            if (entries.stream().noneMatch { e -> e.type == VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER && e.name == name }) {
                entries.add(VulkanBindGroupLayout.Entry(VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER, name, null))
            }
        }

        for (sampler in shader.samplers) {
            val namex = sampler.name
            val uniformDescriptionx = pipeline.uniforms.stream()
                .filter { d -> d.name() == namex }
                .findFirst()
            if (uniformDescriptionx.isPresent) {
                if (sampler.dimensions != 5) {
                    throw ShaderCompileException("UTB ($namex) must have type of SpvDimBuffer")
                }

                if (entries.stream().noneMatch { e -> e.type == VulkanBindGroupLayout.VulkanBindGroupEntryType.TEXEL_BUFFER && e.name == namex }) {
                    entries.add(
                        VulkanBindGroupLayout.Entry(VulkanBindGroupLayout.VulkanBindGroupEntryType.TEXEL_BUFFER, namex, texelFormat(pipeline, uniformDescriptionx.get()))
                    )
                }
            } else {
                if (sampler.dimensions != 1 && sampler.dimensions != 3) {
                    throw ShaderCompileException("Sampled texture ($namex) must have type of SpvDim2D or SpvDimCube")
                }

                if (entries.stream().noneMatch { e -> e.type == VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE && e.name == namex }) {
                    entries.add(VulkanBindGroupLayout.Entry(VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE, namex, null))
                }
            }
        }
    }

    private fun texelFormat(pipeline: RenderPipeline, uniform: RenderPipeline.UniformDescription): GpuFormat {
        return if (pipeline.location.namespace == "sodium") GpuFormat.R32_SINT else VulkanConst.toGpuFormat(uniform.textureFormat() ?: error("${uniform.name()} has no texture format"))
    }

    companion object {
        private val MISSING_DRAW_PARAMETER = Pattern.compile("'gl_(?:BaseVertex|BaseInstance|DrawID)ARB' : undeclared identifier")
        const val OPTIONS = "vulkan1.2 auto-bind auto-map debug-info O0"
    }
}
