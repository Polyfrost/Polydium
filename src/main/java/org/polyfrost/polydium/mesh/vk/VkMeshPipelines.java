package org.polyfrost.polydium.mesh.vk;

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTMeshShader;
import org.lwjgl.vulkan.KHRPushDescriptor;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkComputePipelineCreateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDepthStencilStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfo;
import org.lwjgl.vulkan.VkPipelineRepresentativeFragmentTestStateCreateInfoNV;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo;
import org.lwjgl.vulkan.VkPushConstantRange;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.ShaderCompiler;

import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

final class VkMeshPipelines {
    static final int STORAGE = VK10.VK_DESCRIPTOR_TYPE_STORAGE_BUFFER;
    static final int UNIFORM = VK10.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER;
    static final int SAMPLER = VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER;
    static final int FOG_CONSTANTS = 32;

    private static final int DEPTH_FORMAT = VK10.VK_FORMAT_D32_SFLOAT;
    //? if >= 26.2 {
    private static final int DEPTH_COMPARE = VK10.VK_COMPARE_OP_GREATER_OR_EQUAL;
    //?} else
    /*private static final int DEPTH_COMPARE = VK10.VK_COMPARE_OP_LESS_OR_EQUAL;*/
    private static final int GRAPHICS_STAGES = EXTMeshShader.VK_SHADER_STAGE_TASK_BIT_EXT | EXTMeshShader.VK_SHADER_STAGE_MESH_BIT_EXT | VK10.VK_SHADER_STAGE_FRAGMENT_BIT;

    record Layout(long setLayout, long pipelineLayout) {
    }

    record Graphics(long terrain, long raster) {
    }

    private final VkDevice device;
    private final boolean box;
    private final boolean representativeTest;
    private final List<Long> modules = new ArrayList<>();
    private final long terrainTask, terrainMesh, terrainFrag;
    private final long rasterTask, rasterMesh, rasterFrag;
    private final Map<String, Graphics> graphics = new Object2ObjectOpenHashMap<>();

    final Layout compactLayout;
    final Layout terrainLayout;
    final Layout rasterLayout;
    final long compact;

    VkMeshPipelines(VkDevice device, boolean box, boolean representativeTest, int terrainBuffers, long quadsPerBuffer) {
        this.device = device;
        this.box = box;
        this.representativeTest = representativeTest;

        List<String> defines = new ArrayList<>();
        if (Nvidium.config.render_fog)
            defines.add("RENDER_FOG");
        String degenerate = System.getProperty("polydium.meshDegenerateCull");
        if (degenerate != null ? Boolean.parseBoolean(degenerate) : Nvidium.config.cull_degenerate_triangles)
            defines.add("CULL_DEGENERATE_TRIANGLES");
        if ("false".equals(System.getProperty("polydium.meshFaceCull")) || !SodiumClientMod.options().performance.useBlockFaceCulling)
            defines.add("NO_FACE_CULL");
        defines.add("TERRAIN_BUFFERS " + terrainBuffers);
        defines.add("QUADS_PER_BUFFER " + quadsPerBuffer + "u");
        defines.add("TASK_SECTIONS " + VkMeshSupport.taskSections);
        defines.add("MESH_INVOCATIONS " + VkMeshSupport.meshInvocations);
        defines.add("LOW_ALPHA_CUTOFF " + Nvidium.lowAlphaCutoff());
        defines.add("MAX_MESH_GROUPS_X " + VkMeshSupport.maxMeshGroupsX + "u");
        defines.add("MAX_MESH_GROUPS_Y " + VkMeshSupport.maxMeshGroupsY + "u");
        defines.add("MAX_MESH_GROUPS_TOTAL " + VkMeshSupport.maxMeshGroupsTotal + "u");
        if (VkMeshSupport.localPrimitives)
            defines.add("LOCAL_PRIMITIVE_OUTPUT");
        if (VkMeshSupport.localVertices)
            defines.add("LOCAL_VERTEX_OUTPUT");
        if (VkMeshSupport.coherentTaskReads)
            defines.add("COHERENT_TASK_READS");

        this.terrainTask = this.module("terrain.task", ShaderCompiler.KIND_TASK, defines);
        this.terrainMesh = this.module("terrain.mesh", ShaderCompiler.KIND_MESH, defines);
        this.terrainFrag = this.module("terrain.frag", ShaderCompiler.KIND_FRAGMENT, defines);
        this.rasterTask = box ? this.module("section_raster.task", ShaderCompiler.KIND_TASK, defines) : 0L;
        this.rasterMesh = box ? this.module("section_raster.mesh", ShaderCompiler.KIND_MESH, defines) : 0L;
        this.rasterFrag = box ? this.module("section_raster.frag", ShaderCompiler.KIND_FRAGMENT, defines) : 0L;

        this.compactLayout = this.layout(VK10.VK_SHADER_STAGE_COMPUTE_BIT, 0, new int[]{1, 1, 1, 1, 1}, STORAGE, STORAGE, STORAGE, STORAGE, STORAGE);
        this.terrainLayout = this.layout(GRAPHICS_STAGES, FOG_CONSTANTS, new int[]{1, 1, 1, terrainBuffers, 1, 1, 1}, UNIFORM, STORAGE, STORAGE, STORAGE, SAMPLER, SAMPLER, STORAGE);
        this.rasterLayout = this.layout(GRAPHICS_STAGES, 0, new int[]{1, 1, 1, 1, 1}, UNIFORM, STORAGE, STORAGE, STORAGE, STORAGE);

        List<String> compactDefines = new ArrayList<>(List.of("TASK_SECTIONS " + VkMeshSupport.taskSections));
        if (!box)
            compactDefines.add("SODIUM_OCCLUSION");
        long compactModule = ShaderCompiler.compileToModule(device, "compact.comp",
            ShaderCompiler.preprocess("polydium", "mesh/vk/compact.comp", compactDefines), ShaderCompiler.KIND_COMPUTE);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkComputePipelineCreateInfo.Buffer info = VkComputePipelineCreateInfo.calloc(1, stack);
            info.get(0).sType$Default().layout(this.compactLayout.pipelineLayout).stage()
                .sType$Default().stage(VK10.VK_SHADER_STAGE_COMPUTE_BIT).module(compactModule).pName(stack.UTF8("main"));
            LongBuffer handle = stack.mallocLong(1);
            check(VK10.vkCreateComputePipelines(device, VK10.VK_NULL_HANDLE, info, null, handle), "vkCreateComputePipelines");
            this.compact = handle.get(0);
        } finally {
            VK10.vkDestroyShaderModule(device, compactModule, null);
        }
    }

    private long module(String name, int kind, List<String> defines) {
        long module = ShaderCompiler.compileToModule(this.device, name, ShaderCompiler.preprocess("polydium", "mesh/vk/" + name, defines), kind);
        this.modules.add(module);
        return module;
    }

    private Layout layout(int stages, int constantBytes, int[] counts, int... types) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDescriptorSetLayoutBinding.Buffer bindings = VkDescriptorSetLayoutBinding.calloc(types.length, stack);
            for (int binding = 0; binding < types.length; binding++)
                bindings.get(binding).binding(binding).descriptorType(types[binding]).descriptorCount(counts[binding]).stageFlags(stages);

            VkDescriptorSetLayoutCreateInfo setInfo = VkDescriptorSetLayoutCreateInfo.calloc(stack).sType$Default()
                .flags(KHRPushDescriptor.VK_DESCRIPTOR_SET_LAYOUT_CREATE_PUSH_DESCRIPTOR_BIT_KHR).pBindings(bindings);
            LongBuffer handle = stack.mallocLong(1);
            check(VK10.vkCreateDescriptorSetLayout(this.device, setInfo, null, handle), "vkCreateDescriptorSetLayout");
            long setLayout = handle.get(0);

            VkPipelineLayoutCreateInfo layoutInfo = VkPipelineLayoutCreateInfo.calloc(stack).sType$Default().pSetLayouts(stack.longs(setLayout));
            if (constantBytes > 0)
                layoutInfo.pPushConstantRanges(VkPushConstantRange.calloc(1, stack).stageFlags(VK10.VK_SHADER_STAGE_FRAGMENT_BIT).offset(0).size(constantBytes));
            check(VK10.vkCreatePipelineLayout(this.device, layoutInfo, null, handle), "vkCreatePipelineLayout");
            return new Layout(setLayout, handle.get(0));
        }
    }

    Graphics graphics(int[] colorFormats) {
        return this.graphics.computeIfAbsent(Arrays.toString(colorFormats), key -> new Graphics(
            this.graphics(this.terrainTask, this.terrainMesh, this.terrainFrag, this.terrainLayout, colorFormats, true),
            this.box ? this.graphics(this.rasterTask, this.rasterMesh, this.rasterFrag, this.rasterLayout, colorFormats, false) : 0L));
    }

    private long graphics(long task, long mesh, long fragment, Layout layout, int[] colorFormats, boolean terrain) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPipelineShaderStageCreateInfo.Buffer stages = VkPipelineShaderStageCreateInfo.calloc(3, stack);
            stages.get(0).sType$Default().stage(EXTMeshShader.VK_SHADER_STAGE_TASK_BIT_EXT).module(task).pName(stack.UTF8("main"));
            stages.get(1).sType$Default().stage(EXTMeshShader.VK_SHADER_STAGE_MESH_BIT_EXT).module(mesh).pName(stack.UTF8("main"));
            stages.get(2).sType$Default().stage(VK10.VK_SHADER_STAGE_FRAGMENT_BIT).module(fragment).pName(stack.UTF8("main"));

            VkPipelineRasterizationStateCreateInfo rasterization = VkPipelineRasterizationStateCreateInfo.calloc(stack).sType$Default()
                .polygonMode(VK10.VK_POLYGON_MODE_FILL).cullMode(terrain ? VK10.VK_CULL_MODE_BACK_BIT : VK10.VK_CULL_MODE_NONE)
                .frontFace(VK10.VK_FRONT_FACE_CLOCKWISE).lineWidth(1.0F);
            VkPipelineDepthStencilStateCreateInfo depth = VkPipelineDepthStencilStateCreateInfo.calloc(stack).sType$Default()
                .depthTestEnable(true).depthWriteEnable(terrain).depthCompareOp(DEPTH_COMPARE);

            VkPipelineColorBlendAttachmentState.Buffer blend = VkPipelineColorBlendAttachmentState.calloc(colorFormats.length, stack);
            for (int i = 0; i < colorFormats.length; i++)
                blend.get(i).colorWriteMask(terrain && i == 0 ? 0xF : 0);
            VkPipelineColorBlendStateCreateInfo colorBlend = VkPipelineColorBlendStateCreateInfo.calloc(stack).sType$Default().pAttachments(blend);

            VkPipelineRenderingCreateInfo rendering = VkPipelineRenderingCreateInfo.calloc(stack).sType$Default()
                .colorAttachmentCount(colorFormats.length).pColorAttachmentFormats(stack.ints(colorFormats)).depthAttachmentFormat(DEPTH_FORMAT);
            if (!terrain && this.representativeTest) {
                rendering.pNext(VkPipelineRepresentativeFragmentTestStateCreateInfoNV.calloc(stack).sType$Default()
                    .representativeFragmentTestEnable(true).address());
            }

            VkGraphicsPipelineCreateInfo.Buffer info = VkGraphicsPipelineCreateInfo.calloc(1, stack);
            info.get(0).sType$Default().pNext(rendering.address()).pStages(stages)
                .pRasterizationState(rasterization).pDepthStencilState(depth).pColorBlendState(colorBlend)
                .pViewportState(VkPipelineViewportStateCreateInfo.calloc(stack).sType$Default().viewportCount(1).scissorCount(1))
                .pMultisampleState(VkPipelineMultisampleStateCreateInfo.calloc(stack).sType$Default().rasterizationSamples(VK10.VK_SAMPLE_COUNT_1_BIT))
                .pDynamicState(VkPipelineDynamicStateCreateInfo.calloc(stack).sType$Default().pDynamicStates(stack.ints(VK10.VK_DYNAMIC_STATE_VIEWPORT, VK10.VK_DYNAMIC_STATE_SCISSOR)))
                .layout(layout.pipelineLayout);
            LongBuffer handle = stack.mallocLong(1);
            check(VK10.vkCreateGraphicsPipelines(this.device, VK10.VK_NULL_HANDLE, info, null, handle), "vkCreateGraphicsPipelines");
            return handle.get(0);
        }
    }

    void destroy() {
        for (Graphics pipelines : this.graphics.values()) {
            VK10.vkDestroyPipeline(this.device, pipelines.terrain, null);
            if (pipelines.raster != 0L)
                VK10.vkDestroyPipeline(this.device, pipelines.raster, null);
        }
        VK10.vkDestroyPipeline(this.device, this.compact, null);
        for (Layout layout : List.of(this.compactLayout, this.terrainLayout, this.rasterLayout)) {
            VK10.vkDestroyPipelineLayout(this.device, layout.pipelineLayout, null);
            VK10.vkDestroyDescriptorSetLayout(this.device, layout.setLayout, null);
        }
        for (long module : this.modules)
            VK10.vkDestroyShaderModule(this.device, module, null);
    }

    static void check(int result, String call) {
        if (result != VK10.VK_SUCCESS)
            throw new IllegalStateException(call + " failed: " + result);
    }
}
//?}
