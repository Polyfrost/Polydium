package org.polyfrost.polydium.vulkan.glsl

import org.polyfrost.polydium.vulkan.VulkanBindGroupLayout
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanUtils
import com.mojang.logging.LogUtils
import java.nio.ByteBuffer
import java.nio.IntBuffer
import java.nio.LongBuffer
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.spvc.Spvc
import org.lwjgl.util.spvc.SpvcReflectedResource
import org.lwjgl.util.spvc.SpvcReflectedResource.Buffer
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkShaderModuleCreateInfo

@JvmRecord data class IntermediaryShaderModule(val name: String, val spirv: ByteBuffer?, val uniformBuffers: List<SpvUniformBuffer>, val samplers: List<SpvSampler>, val outputs: List<SpvVariable>, val inputs: List<SpvVariable>) : AutoCloseable {
    override fun close() {
        MemoryUtil.memFree(this.spirv)
    }

    @Suppress("ThrowsCount") // each way the shader and the pass can disagree gets its own message
    fun rebind(inputVariables: List<String>, entries: List<VulkanBindGroupLayout.Entry>, varyings: Boolean) {
        if (this.spirv == null) {
            error("Attempt to use invalid shader")
        } else {
            val spvAsIntBuffer = this.spirv.asIntBuffer()
            val remainingInputs = HashSet<String>()
            val remainingSamplers = HashSet<String>()
            val remainingUniformBuffers = HashSet<String>()

            for (input in this.inputs) {
                remainingInputs.add(input.name)
            }

            for (uniformBuffer in this.uniformBuffers) {
                remainingUniformBuffers.add(uniformBuffer.name)
            }

            for (sampler in this.samplers) {
                remainingSamplers.add(sampler.name)
            }

            var previousName: String? = null

            for (i in inputVariables.indices) {
                val variableName = inputVariables[i]
                val inputVariable = this.getInputVariable(variableName)
                if (inputVariable != null) {
                    if (variableName != previousName) {
                        spvAsIntBuffer.put(inputVariable.locationOffset, i)
                        remainingInputs.remove(variableName)
                    }

                    previousName = variableName
                }
            }

            for (ix in entries.indices) {
                val entry = entries[ix]
                when (entry.type) {
                    VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER -> {
                        val ubo = this.getUniformBuffer(entry.name)
                        if (ubo != null) {
                            spvAsIntBuffer.put(ubo.bindingOffset, ix)
                            remainingUniformBuffers.remove(entry.name)
                        }
                    }

                    VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE -> {
                        val samplerx = this.getSampler(entry.name)
                        if (samplerx != null) {
                            if (samplerx.dimensions != 1 && samplerx.dimensions != 3) {
                                throw ShaderCompileException(
                                    "Unsupported texture dimensions '${SpvcUtil.imageDimensionToString(samplerx.dimensions)}' for sampler ${entry.name}"
                                )
                            }

                            spvAsIntBuffer.put(samplerx.bindingOffset, ix)
                            remainingSamplers.remove(entry.name)
                        }
                    }

                    VulkanBindGroupLayout.VulkanBindGroupEntryType.TEXEL_BUFFER -> {
                        val sampler = this.getSampler(entry.name)
                        if (sampler != null) {
                            if (sampler.dimensions != 5) {
                                throw ShaderCompileException(
                                    "Unsupported texel buffer dimensions '${SpvcUtil.imageDimensionToString(sampler.dimensions)}' for sampler ${entry.name}"
                                )
                            }

                            spvAsIntBuffer.put(sampler.bindingOffset, ix)
                            remainingSamplers.remove(entry.name)
                        }
                    }
                }
            }

            // like OpenGL, attributes with other names get the ones no other input reads, varyings have nothing to read
            var spareLocation = if (varyings) inputVariables.size else 0
            for (input in this.inputs.filter { it.name in remainingInputs }) {
                while (spareLocation < inputVariables.size && this.getInputVariable(inputVariables[spareLocation]) != null) spareLocation++
                spvAsIntBuffer.put(input.locationOffset, spareLocation++)
            }

            if (!remainingUniformBuffers.isEmpty()) {
                throw ShaderCompileException("Shader expects uniform buffers which are not being provided: $remainingUniformBuffers")
            } else if (!remainingSamplers.isEmpty()) {
                throw ShaderCompileException("Shader expects samplers which are not being provided: $remainingSamplers")
            }
        }
    }

    fun createVulkanShaderModule(device: VulkanDevice): Long {
        if (this.spirv == null) {
            error("Attempt to use invalid shader")
        } else {
            val stack = MemoryStack.stackPush()

            val var5: Long
            try {
                val info = VkShaderModuleCreateInfo.calloc(stack).`sType$Default`().pCode(this.spirv)
                val pointer = stack.callocLong(1)
                VulkanUtils.crashIfFailure(device, VK12.vkCreateShaderModule(device.vkDevice(), info, null, pointer), "Can't compile ${this.name}")
                device.instance().debug().setObjectName(device.vkDevice(), 15, pointer.get(0)) { this.name }
                var5 = pointer.get(0)
            } finally {
                stack.close()
            }

            return var5
        }
    }

    private fun getUniformBuffer(name: String): SpvUniformBuffer? {
        for (ubo in this.uniformBuffers) {
            if (ubo.name == name) {
                return ubo
            }
        }

        return null
    }

    private fun getSampler(name: String): SpvSampler? {
        for (sampler in this.samplers) {
            if (sampler.name == name) {
                return sampler
            }
        }

        return null
    }

    private fun getInputVariable(name: String): SpvVariable? {
        for (variable in this.inputs) {
            if (variable.name == name) {
                return variable
            }
        }

        return null
    }

    companion object {
        @JvmField val INVALID = IntermediaryShaderModule(
            "invalid", null, ArrayList(), ArrayList(), ArrayList(), ArrayList()
        )

        @JvmField val SPVC_LOADED: Boolean = loadSpvc()

        @JvmStatic fun createFromSpirv(filename: String, spirv: ByteBuffer, vertex: Boolean): IntermediaryShaderModule {
            val uniformBuffers = ArrayList<SpvUniformBuffer>()
            val samplers = ArrayList<SpvSampler>()
            val outputs = ArrayList<SpvVariable>()
            val inputs = ArrayList<SpvVariable>()

            if (SPVC_LOADED) {
                reflectWithSpvc(spirv, uniformBuffers, samplers, outputs, inputs)
            } else {
                reflectInJava(spirv, uniformBuffers, samplers, outputs, inputs)
            }

            val spvAsIntBuffer = spirv.asIntBuffer()
            inputs.sortBy { spvAsIntBuffer.get(it.locationOffset) }

            if (vertex) {
                for (i in outputs.indices) {
                    spvAsIntBuffer.put(outputs[i].locationOffset, i)
                }
            }

            return IntermediaryShaderModule(filename, spirv, uniformBuffers, samplers, outputs, inputs)
        }

        private fun loadSpvc(): Boolean {
            try {
                Spvc.getLibrary()
                return true
            } catch (t: Throwable) {
                LogUtils.getLogger().warn("spirv-cross could not be loaded, reading shaders in Java instead: {}", t.toString())
                return false
            }
        }

        private fun reflectInJava(spirv: ByteBuffer, uniformBuffers: MutableList<SpvUniformBuffer>, samplers: MutableList<SpvSampler>, outputs: MutableList<SpvVariable>, inputs: MutableList<SpvVariable>) {
            val reflection = SpirvReflection.parse(spirv.asIntBuffer())

            for (resource in reflection.uniformBuffers) {
                uniformBuffers.add(SpvUniformBuffer(resource.name, reflection.decorationOffset(resource, SpirvReflection.DECORATION_BINDING)))
            }

            for (resource in reflection.sampledImages) {
                val bindingOffset = reflection.decorationOffset(resource, SpirvReflection.DECORATION_BINDING)
                samplers.add(SpvSampler(resource.name, bindingOffset, reflection.imageDimension(resource.typeId)))
            }

            for (resource in reflection.stageOutputs) {
                outputs.add(SpvVariable(resource.name, reflection.decorationOffset(resource, SpirvReflection.DECORATION_LOCATION), 0))
            }

            for (resource in reflection.stageInputs) {
                val locationOffset = reflection.decorationOffset(resource, SpirvReflection.DECORATION_LOCATION)
                inputs.add(SpvVariable(resource.name, locationOffset, reflection.baseType(resource.typeId)))
            }
        }

        private fun reflectWithSpvc(spirv: ByteBuffer, uniformBuffers: MutableList<SpvUniformBuffer>, samplers: MutableList<SpvSampler>, outputs: MutableList<SpvVariable>, inputs: MutableList<SpvVariable>) {
            val stack = MemoryStack.stackPush()

            try {
                val pointer = stack.callocPointer(1)
                val intReturnBuffer = stack.callocInt(1)
                throwIfError(Spvc.spvc_context_create(pointer), "Couldn't create spvc context")
                val context = pointer.get(0)

                try {
                    throwIfError(Spvc.spvc_context_parse_spirv(context, spirv.asIntBuffer(), (spirv.remaining() / 4).toLong(), pointer), "Couldn't parse spirv")
                    val ir = pointer.get(0)
                    throwIfError(Spvc.spvc_context_create_compiler(context, 0, ir, 1, pointer), "Couldn't create compiler")
                    val compiler = pointer.get(0)
                    throwIfError(Spvc.spvc_compiler_create_shader_resources(compiler, pointer), "Couldn't create resource list")
                    val spvcResources = pointer.get(0)
                    val countPointer = stack.callocPointer(1)
                    throwIfError(Spvc.spvc_resources_get_resource_list_for_type(spvcResources, 1, pointer, countPointer), "Couldn't list uniform buffers")
                    var spvcList = pointer.get(0)
                    var spvcCount = countPointer.get(0)
                    var resources = SpvcReflectedResource.create(spvcList, spvcCount.toInt())

                    for (i in 0 until spvcCount.toInt()) {
                        val resource = resources.get(i)
                        val name = resource.nameString()
                        val bindingOffset = getDecorationOffset(compiler, resource, 33, intReturnBuffer)
                        uniformBuffers.add(SpvUniformBuffer(name, bindingOffset))
                    }

                    throwIfError(Spvc.spvc_resources_get_resource_list_for_type(spvcResources, 7, pointer, countPointer), "Couldn't list sampled images")
                    spvcList = pointer.get(0)
                    spvcCount = countPointer.get(0)
                    resources = SpvcReflectedResource.create(spvcList, spvcCount.toInt())

                    for (i in 0 until spvcCount.toInt()) {
                        val resource = resources.get(i)
                        val name = resource.nameString()
                        val bindingOffset = getDecorationOffset(compiler, resource, 33, intReturnBuffer)
                        val typeHandle = Spvc.spvc_compiler_get_type_handle(compiler, resource.type_id())
                        val dimension = Spvc.spvc_type_get_image_dimension(typeHandle)
                        samplers.add(SpvSampler(name, bindingOffset, dimension))
                    }

                    throwIfError(Spvc.spvc_resources_get_resource_list_for_type(spvcResources, 4, pointer, countPointer), "Couldn't list output variables")
                    spvcList = pointer.get(0)
                    spvcCount = countPointer.get(0)
                    resources = SpvcReflectedResource.create(spvcList, spvcCount.toInt())

                    for (i in 0 until spvcCount.toInt()) {
                        val resource = resources.get(i)
                        val name = resource.nameString()
                        val bindingOffset = getDecorationOffset(compiler, resource, 30, intReturnBuffer)
                        outputs.add(SpvVariable(name, bindingOffset, 0))
                    }

                    throwIfError(Spvc.spvc_resources_get_resource_list_for_type(spvcResources, 3, pointer, countPointer), "Couldn't list input variables")
                    spvcList = pointer.get(0)
                    spvcCount = countPointer.get(0)
                    resources = SpvcReflectedResource.create(spvcList, spvcCount.toInt())

                    for (i in 0 until spvcCount.toInt()) {
                        val resource = resources.get(i)
                        val name = resource.nameString()
                        val bindingOffset = getDecorationOffset(compiler, resource, 30, intReturnBuffer)
                        inputs.add(SpvVariable(name, bindingOffset, Spvc.spvc_type_get_basetype(Spvc.spvc_compiler_get_type_handle(compiler, resource.base_type_id()))))
                    }
                } finally {
                    Spvc.spvc_context_destroy(context)
                }
            } finally {
                stack.close()
            }
        }

        private fun throwIfError(result: Int, message: String) {
            if (result != 0) {
                val name = when (result) {
                    -4 -> "SPVC_ERROR_INVALID_ARGUMENT"
                    -3 -> "SPVC_ERROR_OUT_OF_MEMORY"
                    -2 -> "SPVC_ERROR_UNSUPPORTED_SPIRV"
                    -1 -> "SPVC_ERROR_INVALID_SPIRV"
                    else -> Integer.toString(result)
                }
                throw ShaderCompileException("$message ($name)")
            }
        }

        private fun getDecorationOffset(compiler: Long, resource: SpvcReflectedResource, decoration: Int, returnBuffer: IntBuffer): Int {
            if (!Spvc.spvc_compiler_get_binary_offset_for_decoration(compiler, resource.id(), decoration, returnBuffer)) {
                throw ShaderCompileException("Couldn't find byte offset for location decoration of ${resource.nameString()}")
            } else {
                return returnBuffer.get(0)
            }
        }
    }
}
