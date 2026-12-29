package org.polyfrost.polydium.gl;

import java.util.HashSet;
import java.util.Set;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTPipelineRobustness;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceDriverProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceLimits;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkPhysicalDevicePushDescriptorPropertiesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features;
import org.lwjgl.vulkan.VkPipelineRobustnessCreateInfoEXT;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What the backend's device can do. Loading this class needs a running Vulkan backend.
 */
final class Vk {
    static final Logger LOGGER = LoggerFactory.getLogger("polydium/gl");

    private static final Set<String> WARNED = new HashSet<>();

    static final VkDevice device = Host.device();
    static final long vma = Host.vma();
    static final VkPhysicalDevice physicalDevice = device.getPhysicalDevice();

    static final String deviceName, vendorName, driverInfo;
    static final boolean moltenVk;
    /**
     * Whether all memory is host visible at full speed, so nothing needs a staging copy.
     */
    static final boolean unifiedMemory;
    /**
     * How many descriptors a program can push, or -1 when it needs descriptor sets anyway.
     */
    static final int maxPushDescriptors;
    static final boolean drawIndirectCount;
    static final boolean pipelineRobustness = device.getCapabilities().VK_EXT_pipeline_robustness;
    static final boolean indexTypeUint8 = device.getCapabilities().VK_EXT_index_type_uint8;
    static final boolean geometryShader, fillModeNonSolid, logicOp, wideLines, occlusionQueryPrecise, independentBlend, depthClamp;
    static final int maxTextureSize, maxTextureSize3D, maxTextureLayers, maxColorAttachments, minUniformAlignment, minStorageAlignment;
    static final int maxUniformBlockSize, maxStorageBlockSize, maxDrawIndirectCount;
    static final float maxLineWidth, maxPointSize, maxAnisotropy, timestampPeriod;
    static final int[] maxComputeGroupCount = new int[3], maxComputeGroupSize = new int[3];
    static final int maxComputeInvocations, maxComputeSharedMemory;

    static {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceDriverProperties driver = VkPhysicalDeviceDriverProperties.calloc(stack).sType$Default();
            VkPhysicalDevicePushDescriptorPropertiesKHR push = VkPhysicalDevicePushDescriptorPropertiesKHR.calloc(stack).sType$Default();
            if (Host.pushDescriptors()) driver.pNext(push.address());
            VkPhysicalDeviceProperties2 properties2 = VkPhysicalDeviceProperties2.calloc(stack).sType$Default().pNext(driver.address());
            VK12.vkGetPhysicalDeviceProperties2(physicalDevice, properties2);
            VkPhysicalDeviceProperties properties = properties2.properties();
            VkPhysicalDeviceLimits limits = properties.limits();
            deviceName = properties.deviceNameString();
            vendorName = Host.vendor();
            driverInfo = driver.driverInfoString();
            maxPushDescriptors = Host.pushDescriptors() ? push.maxPushDescriptors() : -1;
            moltenVk = driver.driverID() == VK12.VK_DRIVER_ID_MOLTENVK;
            maxTextureSize = limits.maxImageDimension2D();
            maxTextureSize3D = limits.maxImageDimension3D();
            maxTextureLayers = limits.maxImageArrayLayers();
            maxColorAttachments = Math.min(limits.maxColorAttachments(), GlFramebuffer.MAX_COLOR);
            minUniformAlignment = (int) limits.minUniformBufferOffsetAlignment();
            minStorageAlignment = (int) limits.minStorageBufferOffsetAlignment();
            maxUniformBlockSize = clamp(limits.maxUniformBufferRange());
            maxStorageBlockSize = clamp(limits.maxStorageBufferRange());
            maxDrawIndirectCount = clamp(limits.maxDrawIndirectCount());
            maxLineWidth = limits.lineWidthRange(1);
            maxPointSize = limits.pointSizeRange(1);
            maxAnisotropy = limits.maxSamplerAnisotropy();
            timestampPeriod = limits.timestampPeriod();
            for (int i = 0; i < 3; i++) {
                maxComputeGroupCount[i] = clamp(limits.maxComputeWorkGroupCount(i));
                maxComputeGroupSize[i] = clamp(limits.maxComputeWorkGroupSize(i));
            }
            maxComputeInvocations = clamp(limits.maxComputeWorkGroupInvocations());
            maxComputeSharedMemory = clamp(limits.maxComputeSharedMemorySize());

            VkPhysicalDeviceVulkan12Features features12 = VkPhysicalDeviceVulkan12Features.calloc(stack).sType$Default();
            VK12.vkGetPhysicalDeviceFeatures2(physicalDevice, VkPhysicalDeviceFeatures2.calloc(stack).sType$Default().pNext(features12.address()));
            // the count that a shader writes has to stay below the limit, which nobody checks
            drawIndirectCount = features12.drawIndirectCount() && maxDrawIndirectCount == Integer.MAX_VALUE;
            VkPhysicalDeviceFeatures features = Host.features(stack);
            geometryShader = features.geometryShader();
            fillModeNonSolid = features.fillModeNonSolid();
            logicOp = features.logicOp();
            wideLines = features.wideLines();
            occlusionQueryPrecise = features.occlusionQueryPrecise();
            independentBlend = features.independentBlend();
            depthClamp = features.depthClamp();

            VkPhysicalDeviceMemoryProperties memory = VkPhysicalDeviceMemoryProperties.malloc(stack);
            VK12.vkGetPhysicalDeviceMemoryProperties(physicalDevice, memory);
            boolean unified = properties.deviceType() == VK12.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU;
            for (int i = 0; i < memory.memoryHeapCount(); i++) unified &= (memory.memoryHeaps(i).flags() & VK12.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) != 0;
            unifiedMemory = unified;
        }
    }

    private Vk() {
    }

    /**
     * Vulkan's unsigned limits often say 2^32 - 1.
     */
    private static int clamp(int unsigned) {
        return unsigned < 0 ? Integer.MAX_VALUE : unsigned;
    }

    /**
     * Address of what makes a pipeline tolerate accesses outside of buffers and images, as OpenGL drivers do, or 0.
     */
    static long robustness(MemoryStack stack) {
        if (!pipelineRobustness) return 0;
        int buffers = EXTPipelineRobustness.VK_PIPELINE_ROBUSTNESS_BUFFER_BEHAVIOR_ROBUST_BUFFER_ACCESS_EXT;
        return VkPipelineRobustnessCreateInfoEXT.calloc(stack).sType$Default().storageBuffers(buffers).uniformBuffers(buffers).vertexInputs(buffers)
                .images(EXTPipelineRobustness.VK_PIPELINE_ROBUSTNESS_IMAGE_BEHAVIOR_ROBUST_IMAGE_ACCESS_EXT).address();
    }

    /**
     * Tells once what a mod does that won't work.
     */
    static void unsupported(String message) {
        if (WARNED.add(message)) LOGGER.warn(message);
    }

    static void check(int result, String action) {
        if (result < 0) Host.fail(result, "Could not " + action);
    }
}
