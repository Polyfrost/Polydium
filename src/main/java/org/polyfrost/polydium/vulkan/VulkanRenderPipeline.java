package org.polyfrost.polydium.vulkan;

import com.mojang.blaze3d.pipeline.BlendFunction;
import org.polyfrost.polydium.vulkan.compat.BlendFactor;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
//? if < 26.1 {
/*import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.LogicOp;
*///?}
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDepthStencilStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfoKHR;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo;
import org.lwjgl.vulkan.VkPushConstantRange;
import org.lwjgl.vulkan.VkVertexInputAttributeDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDescription;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo.Buffer;

public final class VulkanRenderPipeline implements CompiledRenderPipeline, Destroyable {
  public static final long INVALID_PIPELINE = 0L;
  public static final int SODIUM_PUSH_CONSTANT_RANGE = 20;
  private final RenderPipeline info;
  private final @Nullable DepthStencilState depth;
  private final VulkanDevice device;
  private final long withDepthPipeline;
  private volatile long withoutDepthPipeline;
  private final long pipelineLayout;
  private final VulkanBindGroupLayout layout;
  private final long vertexModule;
  private final long fragmentModule;
  private final Map<String, Integer> inputTypes;

  public VulkanRenderPipeline(
    final RenderPipeline info,
    final @Nullable DepthStencilState depth,
    final VulkanDevice device,
    final long withDepthPipeline,
    final long withoutDepthPipeline,
    final long pipelineLayout,
    final VulkanBindGroupLayout layout,
    final long vertexModule,
    final long fragmentModule
  ) {
    this(info, depth, device, withDepthPipeline, withoutDepthPipeline, pipelineLayout, layout, vertexModule, fragmentModule, Map.of());
  }

  private VulkanRenderPipeline(
    final RenderPipeline info,
    final @Nullable DepthStencilState depth,
    final VulkanDevice device,
    final long withDepthPipeline,
    final long withoutDepthPipeline,
    final long pipelineLayout,
    final VulkanBindGroupLayout layout,
    final long vertexModule,
    final long fragmentModule,
    final Map<String, Integer> inputTypes
  ) {
    this.info = info;
    this.depth = depth;
    this.device = device;
    this.withDepthPipeline = withDepthPipeline;
    this.withoutDepthPipeline = withoutDepthPipeline;
    this.pipelineLayout = pipelineLayout;
    this.layout = layout;
    this.vertexModule = vertexModule;
    this.fragmentModule = fragmentModule;
    this.inputTypes = inputTypes;
  }

  @Override
  public boolean isValid() {
    return this.withDepthPipeline != 0L;
  }

  public RenderPipeline info() {
    return this.info;
  }

  public @Nullable DepthStencilState depth() {
    return this.depth;
  }

  public VulkanDevice device() {
    return this.device;
  }

  public long withDepthPipeline() {
    return this.withDepthPipeline;
  }

  public long withoutDepthPipeline() {
    long pipeline = this.withoutDepthPipeline;
    if (pipeline != 0L || this.withDepthPipeline == 0L) {
      return pipeline;
    }
    synchronized (this) {
      if (this.withoutDepthPipeline == 0L) {
        compile(this.device, this.layout, this.info, this.depth, this.vertexModule, this.fragmentModule, this.inputTypes, this);
      }
      return this.withoutDepthPipeline;
    }
  }

  public long pipelineLayout() {
    return this.pipelineLayout;
  }

  public VulkanBindGroupLayout layout() {
    return this.layout;
  }

  public long vertexModule() {
    return this.vertexModule;
  }

  public long fragmentModule() {
    return this.fragmentModule;
  }

  public static @Nullable DepthStencilState depthState(final RenderPipeline pipeline) {
    //? if >= 26.1 {
    return pipeline.getDepthStencilState();
    //?} else {
    /*CompareOp op = switch (pipeline.getDepthTestFunction()) {
      case NO_DEPTH_TEST -> null;
      case EQUAL_DEPTH_TEST -> CompareOp.EQUAL;
      case LEQUAL_DEPTH_TEST -> CompareOp.LESS_THAN_OR_EQUAL;
      case LESS_DEPTH_TEST -> CompareOp.LESS_THAN;
      case GREATER_DEPTH_TEST -> CompareOp.GREATER_THAN;
    };
    return op == null ? null : new DepthStencilState(op, pipeline.isWriteDepth(), pipeline.getDepthBiasScaleFactor(), pipeline.getDepthBiasConstant());
    *///?}
  }

  public static ColorTargetState colorState(final RenderPipeline pipeline) {
    //? if >= 26.1 {
    return pipeline.getColorTargetState();
    //?} else {
    /*Optional<BlendFunction> blend = pipeline.getColorLogic() == LogicOp.OR_REVERSE
      ? Optional.of(BlendFunction.INVERT)
      : pipeline.getBlendFunction();
    int writeMask = (pipeline.isWriteColor() ? ColorTargetState.WRITE_COLOR : 0) | (pipeline.isWriteAlpha() ? ColorTargetState.WRITE_ALPHA : 0);
    return new ColorTargetState(blend, writeMask);
    *///?}
  }

  public static RenderPipeline.Builder withDepth(final RenderPipeline.Builder builder, final @Nullable DepthStencilState depth) {
    //? if >= 26.1 {
    return builder.withDepthStencilState(Optional.ofNullable(depth));
    //?} else {
    /*if (depth == null) {
      return builder.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false);
    }
    builder.withDepthTestFunction(switch (depth.depthTest()) {
      case EQUAL -> DepthTestFunction.EQUAL_DEPTH_TEST;
      case LESS_THAN_OR_EQUAL -> DepthTestFunction.LEQUAL_DEPTH_TEST;
      case LESS_THAN -> DepthTestFunction.LESS_DEPTH_TEST;
      case GREATER_THAN -> DepthTestFunction.GREATER_DEPTH_TEST;
      default -> throw new IllegalArgumentException("1.21.11 pipelines have no depth test " + depth.depthTest());
    }).withDepthWrite(depth.writeDepth());
    if (depth.depthBiasScaleFactor() != 0.0F || depth.depthBiasConstant() != 0.0F) {
      builder.withDepthBias(depth.depthBiasScaleFactor(), depth.depthBiasConstant());
    }
    return builder;
    *///?}
  }

  public static RenderPipeline.Builder withColor(final RenderPipeline.Builder builder, final ColorTargetState color) {
    //? if >= 26.1 {
    return builder.withColorTargetState(color);
    //?} else {
    /*if (color.blendFunction().isPresent()) {
      builder.withBlend(color.blendFunction().get());
    } else {
      builder.withoutBlend();
    }
    return builder.withColorWrite(color.writeRed(), color.writeAlpha());
    *///?}
  }

  public static VulkanRenderPipeline compile(
    final VulkanDevice device, final VulkanBindGroupLayout layout, final RenderPipeline pipeline, final @Nullable DepthStencilState depth,
    final long vertexModule, final long fragmentModule, final Map<String, Integer> inputTypes, final @Nullable VulkanRenderPipeline existing
  ) {
    long pipelineLayout = existing == null ? 0L : existing.pipelineLayout;
    if (existing == null) {
      try (MemoryStack stack = MemoryStack.stackPush()) {
        VkPipelineLayoutCreateInfo createInfo = VkPipelineLayoutCreateInfo.calloc(stack).sType$Default().pSetLayouts(stack.longs(layout.handle()));
        if (pipeline.getLocation().getNamespace().equals("sodium")) {
          createInfo.pPushConstantRanges(VkPushConstantRange.calloc(1, stack).offset(0).size(SODIUM_PUSH_CONSTANT_RANGE).stageFlags(VK12.VK_SHADER_STAGE_ALL));
        }
        LongBuffer pointer = stack.callocLong(1);
        VulkanUtils.crashIfFailure(
          device, VK12.vkCreatePipelineLayout(device.vkDevice(), createInfo, null, pointer), "Can't create pipeline for " + pipeline.getLocation()
        );
        pipelineLayout = pointer.get(0);
        device.instance().debug().setObjectName(device.vkDevice(), 17, pipelineLayout, () -> "Pipeline layout for " + pipeline.getLocation());
      }
    }

    MemoryStack stack = MemoryStack.stackPush();

    VulkanRenderPipeline var38;
    try {
      Buffer shaderStages = VkPipelineShaderStageCreateInfo.calloc(2, stack);
      ByteBuffer nameMain = stack.UTF8("main");
      VkPipelineShaderStageCreateInfo vertexStage = VkPipelineShaderStageCreateInfo.calloc(stack).sType$Default().stage(1).module(vertexModule).pName(nameMain);
      VkPipelineShaderStageCreateInfo fragmentStage = VkPipelineShaderStageCreateInfo.calloc(stack)
        .sType$Default()
        .stage(16)
        .module(fragmentModule)
        .pName(nameMain);
      ((Buffer)((Buffer)shaderStages.put(vertexStage)).put(fragmentStage)).flip();
      VertexFormat vertexFormat = pipeline.getVertexFormat();
      VkVertexInputAttributeDescription.Buffer vertexAttributeDescriptions = VkVertexInputAttributeDescription.calloc(
        vertexFormat.getElements().size(), stack
      );
      VkVertexInputBindingDescription.Buffer vertexBindingDescriptions = VkVertexInputBindingDescription.calloc(1, stack)
        .binding(0)
        .stride(vertexFormat.getVertexSize())
        .inputRate(0);
      int attribLocation = 0;
      List<String> attribNames = vertexFormat.getElementAttributeNames();

      for (VertexFormatElement element : vertexFormat.getElements()) {
        vertexAttributeDescriptions.get(attribLocation)
          .location(attribLocation)
          .binding(0)
          .offset(vertexFormat.getOffset(element))
          .format(VulkanConst.toVk(element, inputTypes.getOrDefault(attribNames.get(attribLocation), 0)));
        attribLocation++;
      }

      VkPipelineVertexInputStateCreateInfo vertexInputState = VkPipelineVertexInputStateCreateInfo.calloc(stack)
        .sType$Default()
        .pVertexAttributeDescriptions(vertexAttributeDescriptions)
        .pVertexBindingDescriptions(vertexBindingDescriptions);
      VkPipelineInputAssemblyStateCreateInfo inputAssemblyState = VkPipelineInputAssemblyStateCreateInfo.calloc(stack)
        .sType$Default()
        .topology(VulkanConst.toVk(pipeline.getVertexFormatMode()));
      VkPipelineRasterizationStateCreateInfo rasterizationState = VkPipelineRasterizationStateCreateInfo.calloc(stack)
        .sType$Default()
        .polygonMode(device.fillModeNonSolid() ? VulkanConst.toVk(pipeline.getPolygonMode()) : 0)
        .cullMode(pipeline.isCull() ? 2 : 0)
        .frontFace(MoulberryVulkan.cullFront(pipeline) ? 0 : 1)
        .lineWidth(1.0F);
      VkPipelineDepthStencilStateCreateInfo depthStencilState = VkPipelineDepthStencilStateCreateInfo.calloc(stack).sType$Default();
      if (depth != null) {
        rasterizationState.depthBiasEnable(depth.depthBiasConstant() != 0.0F || depth.depthBiasScaleFactor() != 0.0F);
        rasterizationState.depthBiasConstantFactor(depth.depthBiasConstant());
        rasterizationState.depthBiasSlopeFactor(depth.depthBiasScaleFactor());
        depthStencilState.depthTestEnable(true);
        depthStencilState.depthWriteEnable(depth.writeDepth());
        depthStencilState.depthCompareOp(VulkanConst.toVk(depth.depthTest()));
      }

      ColorTargetState[] colorTargetStates = VulkanActive.COLOR_TARGETS.getOrDefault(pipeline, new ColorTargetState[]{colorState(pipeline)});
      VkPipelineColorBlendAttachmentState.Buffer blendAttachments = VkPipelineColorBlendAttachmentState.calloc(colorTargetStates.length, stack);
      IntBuffer colorAttachmentFormats = stack.mallocInt(colorTargetStates.length);
      int[] colorFormats = new int[colorTargetStates.length];
      for (int i = 0; i < colorTargetStates.length; i++) {
        blendAttachments.position(i);
        blendAttachments.colorWriteMask(VulkanConst.toVk(colorTargetStates[i]));
        if (colorTargetStates[i].blendFunction().isPresent()) {
          applyBlendInformation(blendAttachments, colorTargetStates[i].blendFunction().get());
        }
        colorFormats[i] = VulkanConst.toVk(MoulberryVulkan.colorFormat(pipeline));
        colorAttachmentFormats.put(i, colorFormats[i]);
      }
      blendAttachments.position(0);

      VkPipelineColorBlendStateCreateInfo colorBlendState = VkPipelineColorBlendStateCreateInfo.calloc(stack).sType$Default().pAttachments(blendAttachments);
      VkPipelineViewportStateCreateInfo viewportState = VkPipelineViewportStateCreateInfo.calloc(stack).sType$Default().scissorCount(1).viewportCount(1);
      VkPipelineMultisampleStateCreateInfo multisampleState = VkPipelineMultisampleStateCreateInfo.calloc(stack)
        .sType$Default()
        .rasterizationSamples(1)
        .sampleShadingEnable(false);
      VkPipelineDynamicStateCreateInfo dynamicStateInfo = VkPipelineDynamicStateCreateInfo.calloc(stack).sType$Default().pDynamicStates(stack.ints(1, 0));
      VkPipelineRenderingCreateInfoKHR renderingInfo = VkPipelineRenderingCreateInfoKHR.calloc(stack).sType$Default();
      renderingInfo.pColorAttachmentFormats(colorAttachmentFormats);
      renderingInfo.depthAttachmentFormat(126);
      VkGraphicsPipelineCreateInfo.Buffer createInfo = VkGraphicsPipelineCreateInfo.calloc(1, stack)
        .sType$Default()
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
        .layout(pipelineLayout);
      if (device.dynamicRendering()) {
        createInfo.pNext(renderingInfo);
      } else {
        createInfo.renderPass(device.renderPassCache().getRenderPass(126, colorFormats)).subpass(0);
      }
      LongBuffer pointer = stack.callocLong(1);
      long withDepthPipeline = existing == null ? 0L : existing.withDepthPipeline;
      if (existing == null) {
        VulkanUtils.crashIfFailure(
          device, VK12.vkCreateGraphicsPipelines(device.vkDevice(), 0L, createInfo, null, pointer), "Can't compile pipeline " + pipeline.getLocation()
        );
        withDepthPipeline = pointer.get(0);
        device.instance().debug().setObjectName(device.vkDevice(), 19, withDepthPipeline, () -> "Pipeline " + pipeline.getLocation());
      }
      // Built even for depth-tested pipelines: mods written against GL may use them in passes without a depth attachment
      long withoutDepthPipeline = 0L;
      if (existing != null || !PolydiumToggles.lazyDepthlessPipelines) {
        renderingInfo.depthAttachmentFormat(0);
        if (!device.dynamicRendering()) {
          createInfo.renderPass(device.renderPassCache().getRenderPass(0, colorFormats));
        }
        VulkanUtils.crashIfFailure(
          device, VK12.vkCreateGraphicsPipelines(device.vkDevice(), 0L, createInfo, null, pointer), "Can't compile pipeline " + pipeline.getLocation()
        );
        withoutDepthPipeline = pointer.get(0);
        device.instance().debug().setObjectName(device.vkDevice(), 19, withoutDepthPipeline, () -> "Pipeline " + pipeline.getLocation());
      }

      if (existing != null) {
        existing.withoutDepthPipeline = withoutDepthPipeline;
        var38 = existing;
      } else {
        var38 = new VulkanRenderPipeline(
          pipeline, depth, device, withDepthPipeline, withoutDepthPipeline, pipelineLayout, layout, vertexModule, fragmentModule, inputTypes
        );
      }
    } catch (Throwable var42) {
      if (stack != null) {
        try {
          stack.close();
        } catch (Throwable var39) {
          var42.addSuppressed(var39);
        }
      }

      throw var42;
    }

    if (stack != null) {
      stack.close();
    }

    return var38;
  }

  @Override
  public synchronized void destroy() {
    if (this.withDepthPipeline != 0L) {
      VK12.vkDestroyPipeline(this.device.vkDevice(), this.withoutDepthPipeline, null);
      VK12.vkDestroyPipeline(this.device.vkDevice(), this.withDepthPipeline, null);
      VK12.vkDestroyPipelineLayout(this.device.vkDevice(), this.pipelineLayout, null);
      VK12.vkDestroyDescriptorSetLayout(this.device.vkDevice(), this.layout.handle(), null);
      VK12.vkDestroyShaderModule(this.device.vkDevice(), this.vertexModule, null);
      VK12.vkDestroyShaderModule(this.device.vkDevice(), this.fragmentModule, null);
    }
  }

  private static void applyBlendInformation(
    final VkPipelineColorBlendAttachmentState.Buffer blendAttachments, final BlendFunction blendFunction
  ) {
    blendAttachments.blendEnable(true)
      .colorBlendOp(0)
      .alphaBlendOp(0)
      .dstAlphaBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.destAlpha().name())))
      .dstColorBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.destColor().name())))
      .srcAlphaBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.sourceAlpha().name())))
      .srcColorBlendFactor(VulkanConst.toVk(BlendFactor.valueOf(blendFunction.sourceColor().name())));
  }
}
