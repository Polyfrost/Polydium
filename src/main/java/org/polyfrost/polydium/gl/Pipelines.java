package org.polyfrost.polydium.gl;

import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL12C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkFormatProperties;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDepthStencilStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfo;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPipelineVertexInputDivisorStateCreateInfoEXT;
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo;
import org.lwjgl.vulkan.VkSpecializationInfo;
import org.lwjgl.vulkan.VkSpecializationMapEntry;
import org.lwjgl.vulkan.VkStencilOpState;
import org.lwjgl.vulkan.VkVertexInputAttributeDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDivisorDescriptionEXT;

/**
 * The pipeline cache. A key has all state a pipeline bakes, as ints: program, attachment formats, topology, raster, depth and
 * stencil state, blend state of the draw buffers in use, and the vertex layout.
 */
final class Pipelines {
    private static final int PROGRAM = 0, FORMATS = 1, TOPOLOGY = 2, RASTER = 3, STENCIL_FRONT = 4, STENCIL_BACK = 5, POINT_SIZE = 6, BLENDS = 7;
    /**
     * Ints per draw buffer in a key.
     */
    private static final int BLEND_SIZE = 2;

    private static final int DEPTH_TEST = 1 << 8, DEPTH_WRITE = 1 << 9, STENCIL_TEST = 1 << 10, DEPTH_CLAMP = 1 << 11, LOGIC_OP = 1 << 12;

    private static final Map<Key, Pipeline> CACHE = new HashMap<>();
    private static final int[] SCRATCH = new int[BLENDS + GlFramebuffer.MAX_COLOR * BLEND_SIZE + GlDraw.LAYOUT_SIZE];
    private static final int[] FORMAT_SUPPORT = new int[128];

    private static final Pipeline NONE = new Pipeline(new Key(new int[0], 0), 0);
    /**
     * Only for lookups, so that finding a pipeline allocates nothing.
     */
    private static final Key LOOKUP = new Key(SCRATCH, 0);
    private static Pipeline last = NONE;

    private record Pipeline(Key key, long handle) {
    }

    private static final class Key {
        final int[] data;
        int size;

        Key(int[] data, int size) {
            this.data = data;
            this.size = size;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key that && Arrays.equals(data, 0, size, that.data, 0, that.size);
        }

        @Override
        public int hashCode() {
            int hash = 1;
            for (int i = 0; i < size; i++) hash = 31 * hash + data[i];
            return hash;
        }
    }

    private Pipelines() {
    }

    /**
     * Pipeline for the current state. {@code layout} is a vertex layout as {@link GlDraw} writes it: number of bindings, then
     * {stride, divisor} of each, then {binding, offset, format, location} per attribute.
     */
    static long get(GlProgram program, int topology, int[] layout, int layoutSize) {
        int[] key = SCRATCH;
        GlFramebuffer framebuffer = GlState.drawFramebuffer;
        GlFramebuffers.Formats formats = GlFramebuffers.formats(framebuffer.formatId);
        key[PROGRAM] = program.id;
        key[FORMATS] = framebuffer.formatId;
        key[TOPOLOGY] = topology;
        int raster = GlState.cullFace ? GlState.cullMode == GL11C.GL_FRONT ? 1 : GlState.cullMode == GL11C.GL_BACK ? 2 : 3 : 0;
        // both APIs write the same rows of the image, but Vulkan calls the first one the top
        if (GlState.frontFace == GL11C.GL_CCW) raster |= 4;
        if (GlState.polygonMode != GL11C.GL_FILL && Vk.fillModeNonSolid) raster |= (GlState.polygonMode == GL11C.GL_LINE ? 1 : 2) << 3;
        if (GlState.depthTest && formats.depth() != 0) raster |= DEPTH_TEST | (GlState.depthMask ? DEPTH_WRITE : 0) | (GlState.depthFunc & 7) << 5;
        boolean stencil = GlState.stencilTest && formats.stencil() != 0;
        if (stencil) raster |= STENCIL_TEST;
        if (GlState.depthClamp && Vk.depthClamp) raster |= DEPTH_CLAMP;
        boolean logic = GlState.colorLogicOp && Vk.logicOp;
        if (logic) raster |= LOGIC_OP | (GlState.logicOp & 15) << 13;
        key[RASTER] = raster;
        key[STENCIL_FRONT] = !stencil ? 0 : stencil(GlState.stencilFail, GlState.stencilPass, GlState.stencilDepthFail, GlState.stencilFunc);
        key[STENCIL_BACK] = !stencil ? 0 : stencil(GlState.stencilBackFail, GlState.stencilBackPass, GlState.stencilBackDepthFail, GlState.stencilBackFunc);
        key[POINT_SIZE] = topology == VK12.VK_PRIMITIVE_TOPOLOGY_POINT_LIST ? Float.floatToRawIntBits(GlState.pointSize) : 0;
        int at = BLENDS;
        for (int i = 0; i < formats.color().length; i++) {
            // draw buffer n of the framebuffer has blend state n, and devices without independent blending take the first for all
            int buffer = Vk.independentBlend ? i : 0;
            int[] blend = GlState.blend[buffer];
            boolean on = blend[0] != 0 && !logic;
            key[at++] = GlState.colorMask[buffer] | (on ? 16 : 0);
            key[at++] = !on ? 0 : factor(blend[1]) | factor(blend[2]) << 5 | factor(blend[3]) << 10 | factor(blend[4]) << 15 | equation(blend[5]) << 20 | equation(blend[6]) << 23;
        }
        System.arraycopy(layout, 0, key, at, layoutSize);
        at += layoutSize;
        LOOKUP.size = at;
        if (LOOKUP.equals(last.key)) return last.handle;
        Pipeline pipeline = CACHE.get(LOOKUP);
        if (pipeline == null) {
            Key added = new Key(Arrays.copyOf(key, at), at);
            pipeline = new Pipeline(added, create(program, added.data, formats));
            CACHE.put(added, pipeline);
        }
        last = pipeline;
        return pipeline.handle;
    }

    /**
     * Takes the pipelines of a program that goes away out of the cache.
     */
    static long[] remove(GlProgram program) {
        List<Long> removed = new ArrayList<>();
        CACHE.values().removeIf(pipeline -> {
            if (pipeline.key.data[PROGRAM] != program.id) return false;
            removed.add(pipeline.handle);
            return true;
        });
        last = NONE;
        return removed.stream().mapToLong(Long::longValue).toArray();
    }

    private static int stencil(int fail, int pass, int depthFail, int func) {
        return stencilOp(fail) | stencilOp(pass) << 3 | stencilOp(depthFail) << 6 | (func & 7) << 9;
    }

    private static int stencilOp(int gl) {
        return switch (gl) {
            case GL11C.GL_ZERO -> 1;
            case GL11C.GL_REPLACE -> 2;
            case GL11C.GL_INCR -> 3;
            case GL11C.GL_DECR -> 4;
            case GL11C.GL_INVERT -> 5;
            case GL14C.GL_INCR_WRAP -> 6;
            case GL14C.GL_DECR_WRAP -> 7;
            default -> 0;
        };
    }

    private static int factor(int gl) {
        return switch (gl) {
            case GL11C.GL_ZERO -> 0;
            case GL11C.GL_ONE -> 1;
            case GL11C.GL_SRC_COLOR -> 2;
            case GL11C.GL_ONE_MINUS_SRC_COLOR -> 3;
            case GL11C.GL_DST_COLOR -> 4;
            case GL11C.GL_ONE_MINUS_DST_COLOR -> 5;
            case GL11C.GL_SRC_ALPHA -> 6;
            case GL11C.GL_ONE_MINUS_SRC_ALPHA -> 7;
            case GL11C.GL_DST_ALPHA -> 8;
            case GL11C.GL_ONE_MINUS_DST_ALPHA -> 9;
            case GL14C.GL_CONSTANT_COLOR -> 10;
            case GL14C.GL_ONE_MINUS_CONSTANT_COLOR -> 11;
            case GL14C.GL_CONSTANT_ALPHA -> 12;
            case GL14C.GL_ONE_MINUS_CONSTANT_ALPHA -> 13;
            case GL11C.GL_SRC_ALPHA_SATURATE -> 14;
            case GL33C.GL_SRC1_COLOR -> 15;
            case GL33C.GL_ONE_MINUS_SRC1_COLOR -> 16;
            case GL33C.GL_SRC1_ALPHA -> 17;
            case GL33C.GL_ONE_MINUS_SRC1_ALPHA -> 18;
            default -> 1;
        };
    }

    private static int equation(int gl) {
        return switch (gl) {
            case GL14C.GL_FUNC_SUBTRACT -> 1;
            case GL14C.GL_FUNC_REVERSE_SUBTRACT -> 2;
            case GL14C.GL_MIN -> 3;
            case GL14C.GL_MAX -> 4;
            default -> 0;
        };
    }

    private static long create(GlProgram program, int[] key, GlFramebuffers.Formats formats) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            boolean geometry = program.geometryModule != 0, fragment = program.fragmentModule != 0;
            VkPipelineShaderStageCreateInfo.Buffer stages = VkPipelineShaderStageCreateInfo.calloc(3, stack);
            stages.get().sType$Default().stage(VK12.VK_SHADER_STAGE_VERTEX_BIT).module(program.vertexModule).pName(stack.UTF8("main"));
            if (key[TOPOLOGY] == VK12.VK_PRIMITIVE_TOPOLOGY_POINT_LIST) {
                VkSpecializationMapEntry.Buffer size = VkSpecializationMapEntry.calloc(1, stack).constantID(Glsl.POINT_SIZE_CONSTANT).offset(0).size(4);
                stages.get(0).pSpecializationInfo(VkSpecializationInfo.calloc(stack).pMapEntries(size).pData(stack.malloc(4).putInt(0, key[POINT_SIZE])));
            }
            if (geometry) stages.get().sType$Default().stage(VK12.VK_SHADER_STAGE_GEOMETRY_BIT).module(program.geometryModule).pName(stack.UTF8("main"));
            if (fragment) stages.get().sType$Default().stage(VK12.VK_SHADER_STAGE_FRAGMENT_BIT).module(program.fragmentModule).pName(stack.UTF8("main"));
            stages.flip();

            int colors = formats.color().length, at = BLENDS;
            VkPipelineColorBlendAttachmentState.Buffer blends = VkPipelineColorBlendAttachmentState.calloc(colors, stack);
            for (int i = 0; i < colors; i++) {
                int mask = key[at++], state = key[at++];
                blends.get(i).colorWriteMask(mask & 15).blendEnable((mask & 16) != 0 && blendable(formats.color()[i]))
                        .srcColorBlendFactor(state & 31).dstColorBlendFactor(state >> 5 & 31).srcAlphaBlendFactor(state >> 10 & 31).dstAlphaBlendFactor(state >> 15 & 31)
                        .colorBlendOp(state >> 20 & 7).alphaBlendOp(state >> 23 & 7);
            }

            int raster = key[RASTER];
            VkPipelineDepthStencilStateCreateInfo depthStencil = VkPipelineDepthStencilStateCreateInfo.calloc(stack).sType$Default().maxDepthBounds(1f)
                    .depthTestEnable((raster & DEPTH_TEST) != 0).depthWriteEnable((raster & DEPTH_WRITE) != 0).depthCompareOp(raster >> 5 & 7)
                    .stencilTestEnable((raster & STENCIL_TEST) != 0);
            stencil(depthStencil.front(), key[STENCIL_FRONT]);
            stencil(depthStencil.back(), key[STENCIL_BACK]);
            VkGraphicsPipelineCreateInfo.Buffer info = VkGraphicsPipelineCreateInfo.calloc(1, stack).sType$Default()
                    .pStages(stages)
                    .pVertexInputState(vertexInput(stack, key, at))
                    .pInputAssemblyState(VkPipelineInputAssemblyStateCreateInfo.calloc(stack).sType$Default().topology(key[TOPOLOGY]))
                    .pViewportState(VkPipelineViewportStateCreateInfo.calloc(stack).sType$Default().viewportCount(1).scissorCount(1))
                    .pRasterizationState(VkPipelineRasterizationStateCreateInfo.calloc(stack).sType$Default()
                            .polygonMode(raster >> 3 & 3).cullMode(raster & 3).frontFace((raster & 4) != 0 ? VK12.VK_FRONT_FACE_CLOCKWISE : VK12.VK_FRONT_FACE_COUNTER_CLOCKWISE)
                            .depthClampEnable((raster & DEPTH_CLAMP) != 0).depthBiasEnable(key[TOPOLOGY] >= VK12.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST).lineWidth(1f))
                    .pMultisampleState(VkPipelineMultisampleStateCreateInfo.calloc(stack).sType$Default().rasterizationSamples(1))
                    .pDepthStencilState(depthStencil)
                    .pColorBlendState(VkPipelineColorBlendStateCreateInfo.calloc(stack).sType$Default()
                            .logicOpEnable((raster & LOGIC_OP) != 0).logicOp(raster >> 13 & 15).attachmentCount(colors).pAttachments(blends))
                    .pDynamicState(VkPipelineDynamicStateCreateInfo.calloc(stack).sType$Default().pDynamicStates(stack.ints(
                            VK12.VK_DYNAMIC_STATE_VIEWPORT, VK12.VK_DYNAMIC_STATE_SCISSOR, VK12.VK_DYNAMIC_STATE_LINE_WIDTH, VK12.VK_DYNAMIC_STATE_DEPTH_BIAS,
                            VK12.VK_DYNAMIC_STATE_BLEND_CONSTANTS, VK12.VK_DYNAMIC_STATE_STENCIL_COMPARE_MASK, VK12.VK_DYNAMIC_STATE_STENCIL_WRITE_MASK,
                            VK12.VK_DYNAMIC_STATE_STENCIL_REFERENCE)))
                    .layout(program.pipelineLayout);
            formats(stack, info, formats);
            LongBuffer out = stack.mallocLong(1);
            Vk.check(VK12.vkCreateGraphicsPipelines(Vk.device, 0, info, null, out), "create a pipeline");
            return out.get(0);
        }
    }

    /**
     * Tells a pipeline what it will render to.
     */
    static void formats(MemoryStack stack, VkGraphicsPipelineCreateInfo.Buffer info, GlFramebuffers.Formats formats) {
        info.pNext(VkPipelineRenderingCreateInfo.calloc(stack).sType$Default().pNext(Vk.robustness(stack)).colorAttachmentCount(formats.color().length)
                .pColorAttachmentFormats(stack.ints(formats.color())).depthAttachmentFormat(formats.depth()).stencilAttachmentFormat(formats.stencil()));
    }

    private static void stencil(VkStencilOpState side, int packed) {
        side.failOp(packed & 7).passOp(packed >> 3 & 7).depthFailOp(packed >> 6 & 7).compareOp(packed >> 9 & 7);
    }

    private static VkPipelineVertexInputStateCreateInfo vertexInput(MemoryStack stack, int[] key, int at) {
        int bindings = key[at++], divisorCount = 0;
        VkVertexInputBindingDescription.Buffer binding = VkVertexInputBindingDescription.calloc(bindings, stack);
        VkVertexInputBindingDivisorDescriptionEXT.Buffer divisors = VkVertexInputBindingDivisorDescriptionEXT.calloc(bindings, stack);
        for (int i = 0; i < bindings; i++) {
            int stride = key[at++], divisor = key[at++];
            binding.get(i).binding(i).stride(stride).inputRate(divisor == 0 ? VK12.VK_VERTEX_INPUT_RATE_VERTEX : VK12.VK_VERTEX_INPUT_RATE_INSTANCE);
            if (divisor > 1) divisors.get(divisorCount++).binding(i).divisor(divisor);
        }
        int attributes = (key.length - at) / 4;
        VkVertexInputAttributeDescription.Buffer attribute = VkVertexInputAttributeDescription.calloc(attributes, stack);
        for (int i = 0; i < attributes; i++) attribute.get(i).binding(key[at++]).offset(key[at++]).format(key[at++]).location(key[at++]);
        VkPipelineVertexInputStateCreateInfo info = VkPipelineVertexInputStateCreateInfo.calloc(stack).sType$Default()
                .pVertexBindingDescriptions(binding).pVertexAttributeDescriptions(attribute);
        if (divisorCount > 0) info.pNext(VkPipelineVertexInputDivisorStateCreateInfoEXT.calloc(stack).sType$Default().pVertexBindingDivisors(divisors.limit(divisorCount)));
        return info;
    }

    private static boolean blendable(int format) {
        return format != 0 && (PixelFormats.features(format) & VK12.VK_FORMAT_FEATURE_COLOR_ATTACHMENT_BLEND_BIT) != 0;
    }

    private static boolean fetchable(int format) {
        if (FORMAT_SUPPORT[format] == 0) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VkFormatProperties properties = VkFormatProperties.malloc(stack);
                VK12.vkGetPhysicalDeviceFormatProperties(Vk.physicalDevice, format, properties);
                FORMAT_SUPPORT[format] = (properties.bufferFeatures() & VK12.VK_FORMAT_FEATURE_VERTEX_BUFFER_BIT) != 0 ? 1 : 2;
            }
        }
        return FORMAT_SUPPORT[format] == 1;
    }

    /**
     * VkFormat of a vertex attribute, or 0 when the GPU can't fetch it and the data has to be converted.
     *
     * @param kind scalar type of the shader's input, see {@link Spirv}
     */
    static int attributeFormat(int size, int type, boolean normalized, int kind) {
        int format = format(size, type, normalized, kind);
        if (format != 0 && fetchable(format)) return format;
        // a fourth component the shader doesn't read costs nothing, and few GPUs fetch three small ones
        int wider = size == 3 ? format(4, type, normalized, kind) : 0;
        return wider != 0 && type != GL11C.GL_FLOAT && fetchable(wider) ? wider : 0;
    }

    private static int format(int size, int type, boolean normalized, int kind) {
        if (size == GL12C.GL_BGRA) return VK12.VK_FORMAT_B8G8R8A8_UNORM;
        boolean integer = kind != Spirv.FLOAT;
        return switch (type) {
            case GL11C.GL_FLOAT -> 97 + size * 3;
            case GL11C.GL_UNSIGNED_BYTE -> bytes(size) + (integer ? 4 : normalized ? 0 : 2);
            case GL11C.GL_BYTE -> bytes(size) + (integer ? 5 : normalized ? 1 : 3);
            case GL11C.GL_UNSIGNED_SHORT -> 63 + size * 7 + (integer ? 4 : normalized ? 0 : 2);
            case GL11C.GL_SHORT -> 63 + size * 7 + (integer ? 5 : normalized ? 1 : 3);
            case GL30C.GL_HALF_FLOAT -> 63 + size * 7 + 6;
            case GL11C.GL_UNSIGNED_INT -> integer ? 95 + size * 3 : 0;
            case GL11C.GL_INT -> integer ? 96 + size * 3 : 0;
            case GL12C.GL_UNSIGNED_INT_2_10_10_10_REV -> normalized ? VK12.VK_FORMAT_A2B10G10R10_UNORM_PACK32 : VK12.VK_FORMAT_A2B10G10R10_USCALED_PACK32;
            case GL33C.GL_INT_2_10_10_10_REV -> normalized ? VK12.VK_FORMAT_A2B10G10R10_SNORM_PACK32 : VK12.VK_FORMAT_A2B10G10R10_SSCALED_PACK32;
            default -> 0;
        };
    }

    private static int bytes(int size) {
        return switch (size) {
            case 1 -> VK12.VK_FORMAT_R8_UNORM;
            case 2 -> VK12.VK_FORMAT_R8G8_UNORM;
            case 3 -> VK12.VK_FORMAT_R8G8B8_UNORM;
            default -> VK12.VK_FORMAT_R8G8B8A8_UNORM;
        };
    }
}
