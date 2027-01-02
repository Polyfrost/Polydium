package org.polyfrost.polydium.vulkan

import com.mojang.renderpearl.api.pipeline.BlendFunction
import org.polyfrost.polydium.vulkan.compat.BlendFactor
import org.polyfrost.polydium.vulkan.compat.BlendOp
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
//? if < 26.1 {
/*import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.blaze3d.platform.DepthTestFunction
import com.mojang.blaze3d.platform.LogicOp
*///?}
import java.nio.ByteBuffer
import java.nio.IntBuffer
import java.nio.LongBuffer
import java.util.Optional
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo
import org.lwjgl.vulkan.VkPipelineDepthStencilStateCreateInfo
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfoKHR
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo
import org.lwjgl.vulkan.VkPushConstantRange
import org.lwjgl.vulkan.VkVertexInputAttributeDescription
import org.lwjgl.vulkan.VkVertexInputBindingDescription
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo.Buffer

class VulkanRenderPipeline(
    val info: RenderPipeline, val depth: DepthStencilState?, private val device: VulkanDevice, val withDepthPipeline: Long, @get:JvmName("pipelineLayout") val pipelineLayout: Long, @get:JvmName("layout") val layout: VulkanBindGroupLayout,
    private val vertexModule: Long, private val fragmentModule: Long, private val inputTypes: Map<String, Int> = mapOf()
) : CompiledRenderPipeline, Destroyable {
    // Iris changes what the pipeline returns while it draws the level
    private val vertexFormat: VertexFormat = info.vertexFormat
    private var lazyWithoutDepth = 0L
    internal val inputNames: Set<String> by lazy(LazyThreadSafetyMode.NONE) { this.layout.entries.mapTo(HashSet()) { it.name } }
    //? if >= 26.1
    internal var polytoneInputs: Any? = null

    // built on first use: few passes have no depth attachment, but mods written against GL may use any pipeline in one
    val withoutDepthPipeline: Long
        get() {
            if (this.lazyWithoutDepth == 0L && this.isValid()) {
                this.lazyWithoutDepth = createPipeline(this.device, this.pipelineLayout, this.info, this.vertexFormat, this.depth, this.vertexModule, this.fragmentModule, this.inputTypes, VK12.VK_FORMAT_UNDEFINED)
            }
            return this.lazyWithoutDepth
        }

    override fun isValid(): Boolean = this.withDepthPipeline != 0L

    override fun destroy() {
        if (this.withDepthPipeline != 0L) {
            VK12.vkDestroyPipeline(this.device.vkDevice(), this.lazyWithoutDepth, null)
            VK12.vkDestroyPipeline(this.device.vkDevice(), this.withDepthPipeline, null)
            VK12.vkDestroyPipelineLayout(this.device.vkDevice(), this.pipelineLayout, null)
            VK12.vkDestroyDescriptorSetLayout(this.device.vkDevice(), this.layout.handle, null)
            VK12.vkDestroyShaderModule(this.device.vkDevice(), this.vertexModule, null)
            VK12.vkDestroyShaderModule(this.device.vkDevice(), this.fragmentModule, null)
        }
    }

    companion object {
        const val INVALID_PIPELINE = 0L
        const val SODIUM_PUSH_CONSTANT_RANGE = 20

        @JvmStatic fun depthState(pipeline: RenderPipeline): DepthStencilState? {
            //? if >= 26.1 {
            return pipeline.depthStencilState
            //?} else {
            /*val op = when (pipeline.depthTestFunction) {
              DepthTestFunction.NO_DEPTH_TEST -> null
              DepthTestFunction.EQUAL_DEPTH_TEST -> CompareOp.EQUAL
              DepthTestFunction.LEQUAL_DEPTH_TEST -> CompareOp.LESS_THAN_OR_EQUAL
              DepthTestFunction.LESS_DEPTH_TEST -> CompareOp.LESS_THAN
              DepthTestFunction.GREATER_DEPTH_TEST -> CompareOp.GREATER_THAN
            }
            return if (op == null) null else DepthStencilState(op, pipeline.isWriteDepth, pipeline.depthBiasScaleFactor, pipeline.depthBiasConstant)
            *///?}
        }

        @JvmStatic fun colorState(pipeline: RenderPipeline): ColorTargetState {
            //? if >= 26.1 {
            return pipeline.colorTargetState
            //?} else {
            /*val blend = if (pipeline.colorLogic == LogicOp.OR_REVERSE)
              Optional.of(BlendFunction.INVERT)
              else pipeline.blendFunction
            val writeMask = (if (pipeline.isWriteColor) ColorTargetState.WRITE_COLOR else 0) or (if (pipeline.isWriteAlpha) ColorTargetState.WRITE_ALPHA else 0)
            return ColorTargetState(blend, writeMask)
            *///?}
        }

        @JvmStatic fun withDepth(builder: RenderPipeline.Builder, depth: DepthStencilState?): RenderPipeline.Builder {
            //? if >= 26.1 {
            return builder.withDepthStencilState(Optional.ofNullable(depth))
            //?} else {
            /*if (depth == null) {
              return builder.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false)
            }
            builder.withDepthTestFunction(when (depth.depthTest) {
              CompareOp.EQUAL -> DepthTestFunction.EQUAL_DEPTH_TEST
              CompareOp.LESS_THAN_OR_EQUAL -> DepthTestFunction.LEQUAL_DEPTH_TEST
              CompareOp.LESS_THAN -> DepthTestFunction.LESS_DEPTH_TEST
              CompareOp.GREATER_THAN -> DepthTestFunction.GREATER_DEPTH_TEST
              else -> throw IllegalArgumentException("1.21.11 pipelines have no depth test ${depth.depthTest}")
            }).withDepthWrite(depth.writeDepth)
            if (depth.depthBiasScaleFactor != 0.0F || depth.depthBiasConstant != 0.0F) {
              builder.withDepthBias(depth.depthBiasScaleFactor, depth.depthBiasConstant)
            }
            return builder
            *///?}
        }

        @JvmStatic fun withColor(builder: RenderPipeline.Builder, color: ColorTargetState): RenderPipeline.Builder {
            //? if >= 26.1 {
            return builder.withColorTargetState(color)
            //?} else {
            /*if (color.blendFunction.isPresent) {
              builder.withBlend(color.blendFunction.get())
            } else {
              builder.withoutBlend()
            }
            return builder.withColorWrite(color.writeRed(), color.writeAlpha())
            *///?}
        }

        @JvmStatic fun compile(
            device: VulkanDevice, layout: VulkanBindGroupLayout, pipeline: RenderPipeline, depth: DepthStencilState?,
            vertexModule: Long, fragmentModule: Long, inputTypes: Map<String, Int>
        ): VulkanRenderPipeline {
            val stack = MemoryStack.stackPush()

            val pipelineLayout: Long
            try {
                val createInfo = VkPipelineLayoutCreateInfo.calloc(stack).`sType$Default`().pSetLayouts(stack.longs(layout.handle))
                if (pipeline.location.namespace == "sodium") {
                    createInfo.pPushConstantRanges(VkPushConstantRange.calloc(1, stack).offset(0).size(SODIUM_PUSH_CONSTANT_RANGE).stageFlags(VK12.VK_SHADER_STAGE_ALL))
                }
                val pointer = stack.callocLong(1)
                VulkanUtils.crashIfFailure(
                    device, VK12.vkCreatePipelineLayout(device.vkDevice(), createInfo, null, pointer), "Can't create pipeline for ${pipeline.location}"
                )
                pipelineLayout = pointer.get(0)
                device.instance().debug().setObjectName(device.vkDevice(), 17, pipelineLayout) { "Pipeline layout for ${pipeline.location}" }
            } finally {
                stack.close()
            }

            val withDepthPipeline = createPipeline(device, pipelineLayout, pipeline, pipeline.vertexFormat, depth, vertexModule, fragmentModule, inputTypes, VK12.VK_FORMAT_D32_SFLOAT)
            return VulkanRenderPipeline(pipeline, depth, device, withDepthPipeline, pipelineLayout, layout, vertexModule, fragmentModule, inputTypes)
        }

        private fun createPipeline(
            device: VulkanDevice, pipelineLayout: Long, pipeline: RenderPipeline, vertexFormat: VertexFormat, depth: DepthStencilState?,
            vertexModule: Long, fragmentModule: Long, inputTypes: Map<String, Int>, depthFormat: Int
        ): Long {
            val stack = MemoryStack.stackPush()
            try {
                val shaderStages = VkPipelineShaderStageCreateInfo.calloc(2, stack)
                val nameMain = stack.UTF8("main")
                val vertexStage = VkPipelineShaderStageCreateInfo.calloc(stack).`sType$Default`().stage(1).module(vertexModule).pName(nameMain)
                val fragmentStage = VkPipelineShaderStageCreateInfo.calloc(stack)
                    .`sType$Default`()
                    .stage(16)
                    .module(fragmentModule)
                    .pName(nameMain)
                ((shaderStages.put(vertexStage)).put(fragmentStage)).flip()
                val vertexAttributeDescriptions = VkVertexInputAttributeDescription.calloc(
                    vertexFormat.elements.size, stack
                )
                val vertexBindingDescriptions = VkVertexInputBindingDescription.calloc(1, stack)
                    .binding(0)
                    .stride(vertexFormat.vertexSize)
                    .inputRate(0)
                var attribLocation = 0
                val attribNames = vertexFormat.elementAttributeNames

                for (element in vertexFormat.elements) {
                    vertexAttributeDescriptions.get(attribLocation)
                        .location(attribLocation)
                        .binding(0)
                        .offset(VulkanConst.vertexOffset(vertexFormat, attribLocation))
                        .format(VulkanConst.toVk(element, inputTypes.getOrDefault(attribNames[attribLocation], 0)))
                    attribLocation++
                }

                val vertexInputState = VkPipelineVertexInputStateCreateInfo.calloc(stack)
                    .`sType$Default`()
                    .pVertexAttributeDescriptions(vertexAttributeDescriptions)
                    .pVertexBindingDescriptions(vertexBindingDescriptions)
                val inputAssemblyState = VkPipelineInputAssemblyStateCreateInfo.calloc(stack)
                    .`sType$Default`()
                    .topology(VulkanConst.toVk(pipeline.vertexFormatMode))
                val rasterizationState = VkPipelineRasterizationStateCreateInfo.calloc(stack)
                    .`sType$Default`()
                    .polygonMode(if (device.fillModeNonSolid()) VulkanConst.toVk(pipeline.polygonMode) else 0)
                    .cullMode(if (pipeline.isCull) 2 else 0)
                    .frontFace(if (MoulberryVulkan.cullFront(pipeline)) 0 else 1)
                    .lineWidth(1.0F)
                val depthStencilState = VkPipelineDepthStencilStateCreateInfo.calloc(stack).`sType$Default`()
                if (depth != null) {
                    rasterizationState.depthBiasEnable(depth.depthBiasConstant != 0.0F || depth.depthBiasScaleFactor != 0.0F)
                    rasterizationState.depthBiasConstantFactor(depth.depthBiasConstant)
                    rasterizationState.depthBiasSlopeFactor(depth.depthBiasScaleFactor)
                    depthStencilState.depthTestEnable(true)
                    depthStencilState.depthWriteEnable(depth.writeDepth)
                    depthStencilState.depthCompareOp(VulkanConst.toVk(depth.depthTest))
                }

                val colorTargetStates = VulkanActive.COLOR_TARGETS.getOrDefault(pipeline, arrayOf(colorState(pipeline)))
                val blendAttachments = VkPipelineColorBlendAttachmentState.calloc(colorTargetStates.size, stack)
                val colorAttachmentFormats = stack.mallocInt(colorTargetStates.size)
                val colorFormats = IntArray(colorTargetStates.size)
                for (i in colorTargetStates.indices) {
                    blendAttachments.position(i)
                    blendAttachments.colorWriteMask(VulkanConst.toVk(colorTargetStates[i]))
                    if (colorTargetStates[i].blendFunction.isPresent) {
                        applyBlendInformation(blendAttachments, colorTargetStates[i].blendFunction.get(), colorBlendOp(pipeline.location.path))
                    }
                    colorFormats[i] = VulkanConst.toVk(MoulberryVulkan.colorFormat(pipeline))
                    colorAttachmentFormats.put(i, colorFormats[i])
                }
                blendAttachments.position(0)

                val colorBlendState = VkPipelineColorBlendStateCreateInfo.calloc(stack).`sType$Default`().pAttachments(blendAttachments)
                val viewportState = VkPipelineViewportStateCreateInfo.calloc(stack).`sType$Default`().scissorCount(1).viewportCount(1)
                val multisampleState = VkPipelineMultisampleStateCreateInfo.calloc(stack)
                    .`sType$Default`()
                    .rasterizationSamples(1)
                    .sampleShadingEnable(false)
                val dynamicStateInfo = VkPipelineDynamicStateCreateInfo.calloc(stack).`sType$Default`().pDynamicStates(stack.ints(1, 0))
                val renderingInfo = VkPipelineRenderingCreateInfoKHR.calloc(stack).`sType$Default`()
                renderingInfo.pColorAttachmentFormats(colorAttachmentFormats)
                renderingInfo.depthAttachmentFormat(depthFormat)
                val createInfo = VkGraphicsPipelineCreateInfo.calloc(1, stack)
                    .`sType$Default`()
                    .flags(0)
                    .pStages(shaderStages)
                    .pVertexInputState(vertexInputState)
                    .pInputAssemblyState(inputAssemblyState)
                    .pRasterizationState(rasterizationState)
                    .pDepthStencilState(depthStencilState)
                    .pColorBlendState(colorBlendState)
                    .pViewportState(viewportState)
                    .pMultisampleState(multisampleState)
                    .pDynamicState(dynamicStateInfo)
                    .layout(pipelineLayout)
                if (device.dynamicRendering()) {
                    createInfo.pNext(renderingInfo)
                } else {
                    createInfo.renderPass(device.renderPassCache().getRenderPass(depthFormat, colorFormats)).subpass(0)
                }
                val pointer = stack.callocLong(1)
                VulkanUtils.crashIfFailure(
                    device, VK12.vkCreateGraphicsPipelines(device.vkDevice(), 0L, createInfo, null, pointer), "Can't compile pipeline ${pipeline.location}"
                )
                val handle = pointer.get(0)
                device.instance().debug().setObjectName(device.vkDevice(), 19, handle) { "Pipeline ${pipeline.location}" }
                return handle
            } finally {
                stack.close()
            }
        }

        // BlendFunction has no op before 26.2, so PolyCrosshair, PolyHitbox and OverflowParticles name it in the pipeline location
        @JvmStatic internal fun colorBlendOp(path: String): BlendOp {
            if (path.endsWith("_op_reverse_subtract")) return BlendOp.REVERSE_SUBTRACT
            if (path.endsWith("_op_min")) return BlendOp.MIN
            if (path.endsWith("_op_max")) return BlendOp.MAX
            return BlendOp.ADD
        }

        private fun applyBlendInformation(
            blendAttachments: VkPipelineColorBlendAttachmentState.Buffer, blendFunction: BlendFunction, colorOp: BlendOp
        ) {
            blendAttachments.blendEnable(true)
                .colorBlendOp(VulkanConst.toVk(colorOp))
                .alphaBlendOp(VulkanConst.toVk(BlendOp.ADD))
                .dstAlphaBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.destAlpha().name)))
                .dstColorBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.destColor().name)))
                .srcAlphaBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.sourceAlpha().name)))
                .srcColorBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.sourceColor().name)))
        }
    }
}
