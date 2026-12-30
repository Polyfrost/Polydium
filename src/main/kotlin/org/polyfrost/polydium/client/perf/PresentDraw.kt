package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.longs.Long2LongMap
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap
import java.nio.ByteBuffer
import org.lwjgl.system.MemoryStack
//? if >= 26.2 {
import org.lwjgl.util.shaderc.Shaderc
//?}
import org.lwjgl.vulkan.KHRDynamicRendering
import org.lwjgl.vulkan.KHRSwapchain
import org.lwjgl.vulkan.KHRSynchronization2
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkAttachmentDescription
import org.lwjgl.vulkan.VkAttachmentReference
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDependencyInfo
import org.lwjgl.vulkan.VkDescriptorImageInfo
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo
import org.lwjgl.vulkan.VkDescriptorPoolSize
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkFramebufferCreateInfo
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo
import org.lwjgl.vulkan.VkImageMemoryBarrier2
import org.lwjgl.vulkan.VkMemoryBarrier2
import org.lwjgl.vulkan.VkPhysicalDevice
import org.lwjgl.vulkan.VkPhysicalDeviceProperties
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfoKHR
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo
import org.lwjgl.vulkan.VkRect2D
import org.lwjgl.vulkan.VkRenderPassBeginInfo
import org.lwjgl.vulkan.VkRenderPassCreateInfo
import org.lwjgl.vulkan.VkRenderingAttachmentInfo
import org.lwjgl.vulkan.VkRenderingInfo
import org.lwjgl.vulkan.VkSamplerCreateInfo
import org.lwjgl.vulkan.VkShaderModuleCreateInfo
import org.lwjgl.vulkan.VkSubpassDependency
import org.lwjgl.vulkan.VkSubpassDescription
import org.lwjgl.vulkan.VkViewport
import org.lwjgl.vulkan.VkWriteDescriptorSet

class PresentDraw(private val device: VkDevice, colorFormat: Int, private val dynamicRendering: Boolean, framesInFlight: Int, shaders: ShaderModules) : AutoCloseable {
    private val sampler: Long
    private val setLayout: Long
    private val pipelineLayout: Long
    private val descriptorPool: Long
    private val sets = LongArray(framesInFlight + 1)
    private val renderPass: Long
    private val pipeline: Long
    private val framebuffers: Long2LongMap = Long2LongOpenHashMap()
    private var nextSet = 0

    fun interface ShaderModules {
        fun create(name: String, source: String, vertex: Boolean): Long
    }

    init {
        val setCount = this.sets.size
        val stack = MemoryStack.stackPush()
        try {
            val pointer = stack.mallocLong(1)
            val samplerInfo = VkSamplerCreateInfo.calloc(stack)
                .`sType$Default`()
                .magFilter(VK10.VK_FILTER_NEAREST)
                .minFilter(VK10.VK_FILTER_NEAREST)
                .mipmapMode(VK10.VK_SAMPLER_MIPMAP_MODE_NEAREST)
                .addressModeU(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                .addressModeV(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                .addressModeW(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
            requireSuccess(VK10.vkCreateSampler(device, samplerInfo, null, pointer), "sampler")
            this.sampler = pointer.get(0)

            val bindings = VkDescriptorSetLayoutBinding.calloc(1, stack)
                .binding(0)
                .descriptorType(VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                .descriptorCount(1)
                .stageFlags(VK10.VK_SHADER_STAGE_FRAGMENT_BIT)
                .pImmutableSamplers(stack.longs(this.sampler))
            val setLayoutInfo = VkDescriptorSetLayoutCreateInfo.calloc(stack).`sType$Default`().pBindings(bindings)
            requireSuccess(VK10.vkCreateDescriptorSetLayout(device, setLayoutInfo, null, pointer), "set layout")
            this.setLayout = pointer.get(0)

            val poolSizes = VkDescriptorPoolSize.calloc(1, stack).type(VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).descriptorCount(setCount)
            val poolInfo = VkDescriptorPoolCreateInfo.calloc(stack).`sType$Default`().maxSets(setCount).pPoolSizes(poolSizes)
            requireSuccess(VK10.vkCreateDescriptorPool(device, poolInfo, null, pointer), "descriptor pool")
            this.descriptorPool = pointer.get(0)

            val layouts = stack.mallocLong(setCount)
            for (i in 0 until setCount) {
                layouts.put(i, this.setLayout)
            }
            val setPointers = stack.mallocLong(setCount)
            val allocateInfo = VkDescriptorSetAllocateInfo.calloc(stack).`sType$Default`().descriptorPool(this.descriptorPool).pSetLayouts(layouts)
            requireSuccess(VK10.vkAllocateDescriptorSets(device, allocateInfo, setPointers), "descriptor sets")
            setPointers.get(this.sets)

            val layoutInfo = VkPipelineLayoutCreateInfo.calloc(stack).`sType$Default`().pSetLayouts(stack.longs(this.setLayout))
            requireSuccess(VK10.vkCreatePipelineLayout(device, layoutInfo, null, pointer), "pipeline layout")
            this.pipelineLayout = pointer.get(0)

            this.renderPass = if (dynamicRendering) 0L else this.createRenderPass(stack, colorFormat)
            this.pipeline = this.createPipeline(stack, colorFormat, shaders)
        } finally {
            stack.close()
        }
    }

    private fun createRenderPass(stack: MemoryStack, colorFormat: Int): Long {
        val attachment = VkAttachmentDescription.calloc(1, stack)
            .format(colorFormat)
            .samples(VK10.VK_SAMPLE_COUNT_1_BIT)
            .loadOp(VK10.VK_ATTACHMENT_LOAD_OP_DONT_CARE)
            .storeOp(VK10.VK_ATTACHMENT_STORE_OP_STORE)
            .stencilLoadOp(VK10.VK_ATTACHMENT_LOAD_OP_DONT_CARE)
            .stencilStoreOp(VK10.VK_ATTACHMENT_STORE_OP_DONT_CARE)
            .initialLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED)
            .finalLayout(KHRSwapchain.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR)
        val colorReference = VkAttachmentReference.calloc(1, stack).attachment(0).layout(VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
        val subpass = VkSubpassDescription.calloc(1, stack)
            .pipelineBindPoint(VK10.VK_PIPELINE_BIND_POINT_GRAPHICS)
            .colorAttachmentCount(1)
            .pColorAttachments(colorReference)
        val dependencies = VkSubpassDependency.calloc(2, stack)
        dependencies.get(0)
            .srcSubpass(VK10.VK_SUBPASS_EXTERNAL)
            .dstSubpass(0)
            .srcStageMask(VK10.VK_PIPELINE_STAGE_ALL_COMMANDS_BIT)
            .srcAccessMask(VK10.VK_ACCESS_MEMORY_WRITE_BIT)
            .dstStageMask(VK10.VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT or VK10.VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT)
            .dstAccessMask(VK10.VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT or VK10.VK_ACCESS_SHADER_READ_BIT)
        dependencies.get(1)
            .srcSubpass(0)
            .dstSubpass(VK10.VK_SUBPASS_EXTERNAL)
            .srcStageMask(VK10.VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT or VK10.VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT)
            .srcAccessMask(VK10.VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT)
            .dstStageMask(VK10.VK_PIPELINE_STAGE_ALL_COMMANDS_BIT)
            .dstAccessMask(VK10.VK_ACCESS_MEMORY_READ_BIT or VK10.VK_ACCESS_MEMORY_WRITE_BIT)
        val renderPassInfo = VkRenderPassCreateInfo.calloc(stack)
            .`sType$Default`()
            .pAttachments(attachment)
            .pSubpasses(subpass)
            .pDependencies(dependencies)
        val pointer = stack.mallocLong(1)
        requireSuccess(VK10.vkCreateRenderPass(this.device, renderPassInfo, null, pointer), "render pass")
        return pointer.get(0)
    }

    private fun createPipeline(stack: MemoryStack, colorFormat: Int, shaders: ShaderModules): Long {
        val vertexModule = shaders.create("polydium_present.vsh", VERTEX, true)
        var fragmentModule = 0L
        try {
            fragmentModule = shaders.create("polydium_present.fsh", FRAGMENT, false)
            val main = stack.UTF8("main")
            val stages = VkPipelineShaderStageCreateInfo.calloc(2, stack)
            stages.get(0).`sType$Default`().stage(VK10.VK_SHADER_STAGE_VERTEX_BIT).module(vertexModule).pName(main)
            stages.get(1).`sType$Default`().stage(VK10.VK_SHADER_STAGE_FRAGMENT_BIT).module(fragmentModule).pName(main)
            val blend = VkPipelineColorBlendAttachmentState.calloc(1, stack).colorWriteMask(0xF)
            val pipelineInfo = VkGraphicsPipelineCreateInfo.calloc(1, stack)
                .`sType$Default`()
                .pStages(stages)
                .pVertexInputState(VkPipelineVertexInputStateCreateInfo.calloc(stack).`sType$Default`())
                .pInputAssemblyState(VkPipelineInputAssemblyStateCreateInfo.calloc(stack).`sType$Default`().topology(VK10.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST))
                .pViewportState(VkPipelineViewportStateCreateInfo.calloc(stack).`sType$Default`().viewportCount(1).scissorCount(1))
                .pRasterizationState(VkPipelineRasterizationStateCreateInfo.calloc(stack).`sType$Default`().cullMode(VK10.VK_CULL_MODE_NONE).lineWidth(1.0f))
                .pMultisampleState(VkPipelineMultisampleStateCreateInfo.calloc(stack).`sType$Default`().rasterizationSamples(VK10.VK_SAMPLE_COUNT_1_BIT))
                .pColorBlendState(VkPipelineColorBlendStateCreateInfo.calloc(stack).`sType$Default`().pAttachments(blend))
                .pDynamicState(VkPipelineDynamicStateCreateInfo.calloc(stack).`sType$Default`().pDynamicStates(stack.ints(VK10.VK_DYNAMIC_STATE_VIEWPORT, VK10.VK_DYNAMIC_STATE_SCISSOR)))
                .layout(this.pipelineLayout)
            if (this.dynamicRendering) {
                pipelineInfo.pNext(VkPipelineRenderingCreateInfoKHR.calloc(stack).`sType$Default`().pColorAttachmentFormats(stack.ints(colorFormat)))
            } else {
                pipelineInfo.renderPass(this.renderPass).subpass(0)
            }
            val pointer = stack.mallocLong(1)
            requireSuccess(VK10.vkCreateGraphicsPipelines(this.device, 0L, pipelineInfo, null, pointer), "pipeline")
            return pointer.get(0)
        } finally {
            VK10.vkDestroyShaderModule(this.device, vertexModule, null)
            if (fragmentModule != 0L) {
                VK10.vkDestroyShaderModule(this.device, fragmentModule, null)
            }
        }
    }

    fun prepare(targetView: Long, width: Int, height: Int): Boolean {
        if (this.dynamicRendering || this.framebuffers.containsKey(targetView)) {
            return true
        }

        val stack = MemoryStack.stackPush()
        try {
            val framebufferInfo = VkFramebufferCreateInfo.calloc(stack)
                .`sType$Default`()
                .renderPass(this.renderPass)
                .attachmentCount(1)
                .pAttachments(stack.longs(targetView))
                .width(width)
                .height(height)
                .layers(1)
            val pointer = stack.mallocLong(1)
            if (VK10.vkCreateFramebuffer(this.device, framebufferInfo, null, pointer) < 0) {
                return false
            }
            this.framebuffers.put(targetView, pointer.get(0))
            return true
        } finally {
            stack.close()
        }
    }

    fun releaseTargets() {
        val iterator = this.framebuffers.values.iterator()
        while (iterator.hasNext()) {
            VK10.vkDestroyFramebuffer(this.device, iterator.nextLong(), null)
        }
        this.framebuffers.clear()
    }

    fun record(commandBuffer: VkCommandBuffer, targetImage: Long, sourceView: Long, targetView: Long, width: Int, height: Int) {
        val set = this.sets[this.nextSet]
        this.nextSet = (this.nextSet + 1) % this.sets.size
        val stack = MemoryStack.stackPush()
        try {
            val image = VkDescriptorImageInfo.calloc(1, stack).imageView(sourceView).imageLayout(VK10.VK_IMAGE_LAYOUT_GENERAL)
            val write = VkWriteDescriptorSet.calloc(1, stack)
                .`sType$Default`()
                .dstSet(set)
                .dstBinding(0)
                .descriptorCount(1)
                .descriptorType(VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                .pImageInfo(image)
            VK10.vkUpdateDescriptorSets(this.device, write, null)

            val area = VkRect2D.calloc(stack)
            area.extent().set(width, height)
            if (this.dynamicRendering) {
                barrier(stack, commandBuffer, targetImage, true)
                val color = VkRenderingAttachmentInfo.calloc(1, stack)
                    .`sType$Default`()
                    .imageView(targetView)
                    .imageLayout(VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                    .loadOp(VK10.VK_ATTACHMENT_LOAD_OP_DONT_CARE)
                    .storeOp(VK10.VK_ATTACHMENT_STORE_OP_STORE)
                KHRDynamicRendering.vkCmdBeginRenderingKHR(commandBuffer, VkRenderingInfo.calloc(stack).`sType$Default`().renderArea(area).layerCount(1).pColorAttachments(color))
            } else {
                val beginInfo = VkRenderPassBeginInfo.calloc(stack)
                    .`sType$Default`()
                    .renderPass(this.renderPass)
                    .framebuffer(this.framebuffers.get(targetView))
                    .renderArea(area)
                VK10.vkCmdBeginRenderPass(commandBuffer, beginInfo, VK10.VK_SUBPASS_CONTENTS_INLINE)
            }

            VK10.vkCmdBindPipeline(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, this.pipeline)
            VK10.vkCmdBindDescriptorSets(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, this.pipelineLayout, 0, stack.longs(set), null)
            VK10.vkCmdSetViewport(commandBuffer, 0, VkViewport.calloc(1, stack).width(width.toFloat()).height(height.toFloat()).maxDepth(1.0f))
            VK10.vkCmdSetScissor(commandBuffer, 0, VkRect2D.calloc(1, stack).put(0, area))
            VK10.vkCmdDraw(commandBuffer, 3, 1, 0, 0)

            if (this.dynamicRendering) {
                KHRDynamicRendering.vkCmdEndRenderingKHR(commandBuffer)
                barrier(stack, commandBuffer, targetImage, false)
            } else {
                VK10.vkCmdEndRenderPass(commandBuffer)
            }
        } finally {
            stack.close()
        }
    }

    private fun barrier(stack: MemoryStack, commandBuffer: VkCommandBuffer, targetImage: Long, before: Boolean) {
        val target = VkImageMemoryBarrier2.calloc(1, stack)
            .`sType$Default`()
            .srcStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT_KHR)
            .srcAccessMask(if (before) 0L else KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT_KHR)
            .dstStageMask(if (before) KHRSynchronization2.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT_KHR else KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR)
            .dstAccessMask(if (before) KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT_KHR else 0L)
            .oldLayout(if (before) VK10.VK_IMAGE_LAYOUT_UNDEFINED else VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
            .newLayout(if (before) VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL else KHRSwapchain.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR)
            .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
            .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
            .image(targetImage)
        target.subresourceRange().aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT).baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1)
        val source = VkMemoryBarrier2.calloc(1, stack).`sType$Default`()
        if (before) {
            source.srcStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR)
                .srcAccessMask(KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR)
                .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT_KHR)
                .dstAccessMask(KHRSynchronization2.VK_ACCESS_2_SHADER_READ_BIT_KHR)
        } else {
            source.srcStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT_KHR)
                .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR)
                .dstAccessMask(KHRSynchronization2.VK_ACCESS_2_MEMORY_READ_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR)
        }
        VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).`sType$Default`().pMemoryBarriers(source).pImageMemoryBarriers(target))
    }

    override fun close() {
        this.releaseTargets()
        VK10.vkDestroyPipeline(this.device, this.pipeline, null)
        if (this.renderPass != 0L) {
            VK10.vkDestroyRenderPass(this.device, this.renderPass, null)
        }
        VK10.vkDestroyPipelineLayout(this.device, this.pipelineLayout, null)
        VK10.vkDestroyDescriptorPool(this.device, this.descriptorPool, null)
        VK10.vkDestroyDescriptorSetLayout(this.device, this.setLayout, null)
        VK10.vkDestroySampler(this.device, this.sampler, null)
    }

    companion object {
        private const val INTEL_VENDOR_ID = 0x8086
        private const val VERTEX = """#version 450
        void main() {
          vec2 corner = vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2);
          gl_Position = vec4(corner * 2.0 - 1.0, 0.0, 1.0);
        }
        """
        private const val FRAGMENT = """#version 450
        layout(set = 0, binding = 0) uniform sampler2D source;
        layout(location = 0) out vec4 color;
        void main() {
          ivec2 pixel = ivec2(gl_FragCoord.xy);
          color = texelFetch(source, ivec2(pixel.x, textureSize(source, 0).y - 1 - pixel.y), 0);
        }
        """

        /** Measured on Iris Xe: 0.87 ms for the draw, 1.24 ms for the blit. */
        @JvmStatic fun beatsBlit(physicalDevice: VkPhysicalDevice): Boolean {
            val stack = MemoryStack.stackPush()
            try {
                val properties = VkPhysicalDeviceProperties.malloc(stack)
                VK10.vkGetPhysicalDeviceProperties(physicalDevice, properties)
                return properties.vendorID() == INTEL_VENDOR_ID && properties.deviceType() == VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU
            } finally {
                stack.close()
            }
        }

        //? if >= 26.2 {
        @JvmStatic fun shadercModule(device: VkDevice, name: String, source: String, vertex: Boolean): Long {
            val kind = if (vertex) Shaderc.shaderc_glsl_vertex_shader else Shaderc.shaderc_glsl_fragment_shader
            val compiler = Shaderc.shaderc_compiler_initialize()
            val options = Shaderc.shaderc_compile_options_initialize()
            var result = 0L
            try {
                Shaderc.shaderc_compile_options_set_target_env(options, Shaderc.shaderc_target_env_vulkan, Shaderc.shaderc_env_version_vulkan_1_1)
                Shaderc.shaderc_compile_options_set_optimization_level(options, Shaderc.shaderc_optimization_level_performance)
                result = Shaderc.shaderc_compile_into_spv(compiler, source, kind, name, "main", options)
                check(Shaderc.shaderc_result_get_compilation_status(result) == Shaderc.shaderc_compilation_status_success) {
                    "Couldn't compile $name: ${Shaderc.shaderc_result_get_error_message(result)}"
                }
                return shaderModule(device, checkNotNull(Shaderc.shaderc_result_get_bytes(result)) { "No SPIR-V for $name" }, name)
            } finally {
                if (result != 0L) {
                    Shaderc.shaderc_result_release(result)
                }
                Shaderc.shaderc_compile_options_release(options)
                Shaderc.shaderc_compiler_release(compiler)
            }
        }
        //?}

        @JvmStatic fun shaderModule(device: VkDevice, spirv: ByteBuffer, name: String): Long {
            val stack = MemoryStack.stackPush()
            try {
                val moduleInfo = VkShaderModuleCreateInfo.calloc(stack).`sType$Default`().pCode(spirv)
                val pointer = stack.mallocLong(1)
                requireSuccess(VK10.vkCreateShaderModule(device, moduleInfo, null, pointer), name)
                return pointer.get(0)
            } finally {
                stack.close()
            }
        }

        private fun requireSuccess(result: Int, what: String) {
            check(result >= 0) { "Failed to create present $what ($result)" }
        }
    }
}
//?}
