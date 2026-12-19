package org.polyfrost.polydium.vulkan;

import org.polyfrost.polydium.client.perf.VmaPolicy;
import org.polyfrost.polydium.client.perf.VulkanHooks;
import org.polyfrost.polydium.client.perf.VulkanSync;
import org.polyfrost.polydium.compat.CwbBorderlessPresent;
import com.mojang.blaze3d.GLFWErrorCapture;
import com.mojang.blaze3d.shaders.GpuDebugOptions;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.api.device.BackendCreationException;
import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.api.device.GpuDevice;
import org.polyfrost.polydium.vulkan.checkpoints.AmdCheckpointExtension;
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension;
import org.polyfrost.polydium.vulkan.checkpoints.NoopCheckpointExtension;
import org.polyfrost.polydium.vulkan.checkpoints.NvidiaCheckpointExtension;
import org.polyfrost.polydium.vulkan.init.VulkanFeature;
import org.polyfrost.polydium.vulkan.init.VulkanPNextStruct;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import java.nio.IntBuffer;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVulkan;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.shaderc.Shaderc;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocatorCreateInfo;
import org.lwjgl.util.vma.VmaVulkanFunctions;
import org.lwjgl.vulkan.VK;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceDynamicRenderingFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceMultiDrawFeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDevicePortabilitySubsetFeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceSynchronization2Features;
import org.lwjgl.vulkan.VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Features;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features;
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo.Buffer;
import org.slf4j.Logger;

@SuppressWarnings({"LabelledBreakTarget", "rawtypes", "try", "unchecked"}) // backported from vanilla's decompiled Vulkan backend and kept close to it
public class VulkanBackend implements GpuBackend {
    private static final Logger LOGGER = LogUtils.getLogger();
    // 26.4-snapshot-1 dropped VK_KHR_dynamic_rendering and VK_KHR_push_descriptor; both are still used when present
    public static final Set<String> REQUIRED_DEVICE_EXTENSIONS = Set.of(
            "VK_EXT_vertex_attribute_divisor", "VK_KHR_swapchain"
    );
    // Forces the render pass / descriptor set fallback on capable hardware, for testing
    private static final boolean FORCE_LEGACY = Boolean.getBoolean("polydium.vulkan.legacyRenderPasses");
    private static final boolean CHECKPOINTS = Boolean.getBoolean("polydium.vulkan.checkpoints");
    public static final VulkanPNextStruct VK10_FEATURES_STRUCT = new VulkanPNextStruct(1000059000, VkPhysicalDeviceProperties2.SIZEOF);
    public static final VulkanPNextStruct VK11_FEATURES_STRUCT = new VulkanPNextStruct(49, VkPhysicalDeviceVulkan11Features.SIZEOF);
    public static final VulkanPNextStruct VK12_FEATURES_STRUCT = new VulkanPNextStruct(51, VkPhysicalDeviceVulkan12Features.SIZEOF);
    public static final VulkanPNextStruct SYNC2_FEATURES_STRUCT = new VulkanPNextStruct(1000314007, VkPhysicalDeviceSynchronization2Features.SIZEOF);
    public static final VulkanPNextStruct DYNAMIC_RENDERING_FEATURES_STRUCT = new VulkanPNextStruct(1000044003, VkPhysicalDeviceDynamicRenderingFeatures.SIZEOF);
    public static final VulkanPNextStruct VERTEX_ATTRIB_DIVISOR_FEATURES_STRUCT = new VulkanPNextStruct(
            1000190002, VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT.SIZEOF
    );
    public static final VulkanPNextStruct MULTI_DRAW_FEATURES_STRUCT = new VulkanPNextStruct(1000392000, VkPhysicalDeviceMultiDrawFeaturesEXT.SIZEOF);
    public static final Set<VulkanFeature> REQUIRED_DEVICE_FEATURES = Set.of(
            new VulkanFeature(VK10_FEATURES_STRUCT, "multiDrawIndirect", VkPhysicalDeviceFeatures.MULTIDRAWINDIRECT),
            new VulkanFeature(VK10_FEATURES_STRUCT, "drawIndirectFirstInstance", VkPhysicalDeviceFeatures.DRAWINDIRECTFIRSTINSTANCE),
            new VulkanFeature(VK10_FEATURES_STRUCT, "samplerAnisotropy", VkPhysicalDeviceFeatures.SAMPLERANISOTROPY),
            new VulkanFeature(VK11_FEATURES_STRUCT, "shaderDrawParameters", VkPhysicalDeviceVulkan11Features.SHADERDRAWPARAMETERS),
            new VulkanFeature(VK12_FEATURES_STRUCT, "timelineSemaphore", VkPhysicalDeviceVulkan12Features.TIMELINESEMAPHORE),
            new VulkanFeature(VK12_FEATURES_STRUCT, "hostQueryReset", VkPhysicalDeviceVulkan12Features.HOSTQUERYRESET),
            new VulkanFeature(
                    VERTEX_ATTRIB_DIVISOR_FEATURES_STRUCT,
                    "vertexAttributeInstanceRateDivisor",
                    VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT.VERTEXATTRIBUTEINSTANCERATEDIVISOR
            )
    );
    private static final VulkanFeature DYNAMIC_RENDERING_FEATURE = new VulkanFeature(
            DYNAMIC_RENDERING_FEATURES_STRUCT, "dynamicRendering", VkPhysicalDeviceDynamicRenderingFeatures.DYNAMICRENDERING
    );
    private static final VulkanFeature SYNC2_FEATURE = new VulkanFeature(
            SYNC2_FEATURES_STRUCT, "synchronization2", VkPhysicalDeviceSynchronization2Features.SYNCHRONIZATION2
    );
    private static final VulkanFeature MULTI_DRAW_FEATURE = new VulkanFeature(
            MULTI_DRAW_FEATURES_STRUCT, "multiDraw", VkPhysicalDeviceMultiDrawFeaturesEXT.MULTIDRAW
    );
    public static final VulkanPNextStruct PORTABILITY_SUBSET_FEATURES_STRUCT = new VulkanPNextStruct(
            1000163000, VkPhysicalDevicePortabilitySubsetFeaturesKHR.SIZEOF
    );
    private static final VulkanFeature TRIANGLE_FANS_FEATURE = new VulkanFeature(
            PORTABILITY_SUBSET_FEATURES_STRUCT, "triangleFans", VkPhysicalDevicePortabilitySubsetFeaturesKHR.TRIANGLEFANS
    );
    private static final VulkanFeature WIREFRAME_FEATURE = new VulkanFeature(
            VK10_FEATURES_STRUCT, "fillModeNonSolid", VkPhysicalDeviceFeatures.FILLMODENONSOLID
    );

    private static Set<VulkanFeature> requiredFeatures(final VulkanPhysicalDevice physicalDevice) {
        if (!physicalDevice.hasDeviceExtension("VK_KHR_portability_subset")) {
            return REQUIRED_DEVICE_FEATURES;
        }

        Set<VulkanFeature> features = new ObjectOpenHashSet(REQUIRED_DEVICE_FEATURES);
        features.add(TRIANGLE_FANS_FEATURE);
        return features;
    }

    public VulkanBackend() {
    }

    @Override
    public String getName() {
        return "Vulkan";
    }

    @Override
    public void setWindowHints() {
        GLFW.glfwWindowHint(139265, 0);
    }

    private static boolean isVulkanLoaderAvailable() {
        try {
            VK.getFunctionProvider();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static @Nullable BackendCreationException loadNativeLibraries() {
        try {
            Objects.requireNonNull(Shaderc.getLibrary());
        } catch (Throwable t) {
            return new BackendCreationException("Failed to load shaderc: " + t);
        }

        try {
            Vma.vmaDestroyAllocator(0L);
        } catch (NullPointerException ignored) {
        } catch (Throwable t) {
            return new BackendCreationException("Failed to load vma: " + t);
        }

        return null;
    }

    public static @Nullable BackendCreationException checkBackendAvailable() {
        if (!isVulkanLoaderAvailable()) {
            return new BackendCreationException("Vulkan loader library is missing");
        }

        BackendCreationException nativeFailure = loadNativeLibraries();
        if (nativeFailure != null) {
            return nativeFailure;
        } else if (!GLFWVulkan.glfwVulkanSupported()) {
            return new BackendCreationException("Vulkan is not supported");
        } else {
            try {
                Object var2;
                try (
                        VulkanInstance instance = new VulkanInstance(0, false, false);
                        VulkanPhysicalDevice physicalDevice = findPhysicalDevice(instance);
                ) {
                    var2 = null;
                }

                return (BackendCreationException) var2;
            } catch (BackendCreationException var8) {
                return var8;
            }
        }
    }

    @Override
    public void handleWindowCreationErrors(final GLFWErrorCapture.@Nullable Error error) throws BackendCreationException {
        if (error != null) {
            throw new BackendCreationException(String.format(Locale.ROOT, "GLFW_ERROR: 0x%X", error.error()));
        } else {
            throw new BackendCreationException("Failed to create window for Vulkan");
        }
    }

    @Override
    public GpuDevice createDevice(
            final long window, final ShaderSource defaultShaderSource, final GpuDebugOptions debugOptions
    ) {
        try {
            return this.createDeviceChecked(window, defaultShaderSource, debugOptions);
        } catch (BackendCreationException e) {
            throw new IllegalStateException(e);
        }
    }

    private GpuDevice createDeviceChecked(
            final long window, final ShaderSource defaultShaderSource, final GpuDebugOptions debugOptions
    ) throws BackendCreationException {
        if (!isVulkanLoaderAvailable()) {
            throw new BackendCreationException("Vulkan loader library is missing");
        } else if (!GLFWVulkan.glfwVulkanSupported()) {
            throw new BackendCreationException("Vulkan is not supported");
        } else {
            Set<String> deviceExtensions = new HashSet<>(REQUIRED_DEVICE_EXTENSIONS);
            VulkanInstance instance = null;
            VulkanPhysicalDevice physicalDevice = null;
            VkDevice device = null;
            long vma = 0L;
            CheckpointExtension checkpointExtension = NoopCheckpointExtension.INSTANCE;

            try {
                boolean renderdocAttached = "1".equals(System.getenv("ENABLE_VULKAN_RENDERDOC_CAPTURE"));
                instance = new VulkanInstance(debugOptions.logLevel(), debugOptions.useLabels() || renderdocAttached, Boolean.getBoolean("polydium.vulkan.validation"));
                physicalDevice = findPhysicalDevice(instance);
                Set<VulkanFeature> enabledFeatures = new ObjectOpenHashSet(requiredFeatures(physicalDevice));
                if (physicalDevice.hasDeviceExtension("VK_KHR_portability_subset")) {
                    deviceExtensions.add("VK_KHR_portability_subset");
                }

                if (!FORCE_LEGACY && physicalDevice.hasDeviceExtension("VK_KHR_synchronization2")
                        && isFeatureSupported(physicalDevice.vkPhysicalDevice(), SYNC2_FEATURE)) {
                    deviceExtensions.add("VK_KHR_synchronization2");
                    enabledFeatures.add(SYNC2_FEATURE);
                }

                //? if >= 26.1 {
                if (CHECKPOINTS && !deviceExtensions.contains("VK_KHR_synchronization2")) {
                    LOGGER.warn("Vulkan checkpoints need synchronization2, disabling them");
                } else
                //?}
                    if (CHECKPOINTS && physicalDevice.hasDeviceExtension("VK_AMD_buffer_marker")) {
                        deviceExtensions.add("VK_AMD_buffer_marker");
                        checkpointExtension = new AmdCheckpointExtension();
                    } else if (CHECKPOINTS && physicalDevice.hasDeviceExtension("VK_NV_device_diagnostic_checkpoints")) {
                        deviceExtensions.add("VK_NV_device_diagnostic_checkpoints");
                        checkpointExtension = new NvidiaCheckpointExtension();
                    }

                if (physicalDevice.hasDeviceExtension("VK_EXT_multi_draw") && isFeatureSupported(physicalDevice.vkPhysicalDevice(), MULTI_DRAW_FEATURE)) {
                    deviceExtensions.add("VK_EXT_multi_draw");
                    enabledFeatures.add(MULTI_DRAW_FEATURE);
                }

                if (!FORCE_LEGACY && physicalDevice.hasDeviceExtension("VK_KHR_dynamic_rendering")
                        && isFeatureSupported(physicalDevice.vkPhysicalDevice(), DYNAMIC_RENDERING_FEATURE)) {
                    deviceExtensions.add("VK_KHR_dynamic_rendering");
                    enabledFeatures.add(DYNAMIC_RENDERING_FEATURE);
                }

                if (!FORCE_LEGACY && physicalDevice.hasDeviceExtension("VK_KHR_push_descriptor")) {
                    deviceExtensions.add("VK_KHR_push_descriptor");
                }

                if (isFeatureSupported(physicalDevice.vkPhysicalDevice(), WIREFRAME_FEATURE)) {
                    enabledFeatures.add(WIREFRAME_FEATURE);
                }

                CwbBorderlessPresent.enableDeviceExtension(deviceExtensions, physicalDevice.hasDeviceExtension(CwbBorderlessPresent.DEVICE_EXTENSION));
                device = createDevice(deviceExtensions, physicalDevice, enabledFeatures);
                vma = createVma(device);
            } catch (BackendCreationException var15) {
                if (vma != 0L) {
                    Vma.vmaDestroyAllocator(vma);
                }

                if (device != null) {
                    VK12.vkDestroyDevice(device, null);
                }

                if (physicalDevice != null) {
                    physicalDevice.close();
                }

                if (instance != null) {
                    instance.close();
                }

                throw var15;
            }

            VulkanDevice vulkanDevice = new VulkanDevice(defaultShaderSource, instance, physicalDevice, deviceExtensions, device, vma, checkpointExtension);
            LOGGER.info(
                    "Vulkan on {} using {}, {} and {}",
                    physicalDevice.deviceName(),
                    vulkanDevice.dynamicRendering() ? "dynamic rendering" : "render passes",
                    vulkanDevice.pushDescriptors() ? "push descriptors" : "descriptor sets",
                    VulkanSync.sync2 ? "synchronization2" : "legacy barriers"
            );
            vulkanDevice.initSurface(window);
            //? if >= 26.1 {
            return new GpuDevice(vulkanDevice);
            //?} else {
            /*return vulkanDevice;
            *///?}
        }
    }

    private static long createVma(final VkDevice vkDevice) throws BackendCreationException {
        MemoryStack stack = MemoryStack.stackPush();

        long var5;
        try {
            VmaVulkanFunctions vmaVulkanFunctions = VmaVulkanFunctions.calloc(stack).set(vkDevice.getPhysicalDevice().getInstance(), vkDevice);
            VmaAllocatorCreateInfo createInfo = VmaAllocatorCreateInfo.calloc(stack)
                    .instance(vkDevice.getPhysicalDevice().getInstance())
                    .vulkanApiVersion(VK12.VK_API_VERSION_1_2)
                    .device(vkDevice)
                    .physicalDevice(vkDevice.getPhysicalDevice())
                    .preferredLargeHeapBlockSize(VmaPolicy.BLOCK_BYTES)
                    .pVulkanFunctions(vmaVulkanFunctions);
            PointerBuffer pointer = stack.callocPointer(1);
            VulkanUtils.throwIfFailure(Vma.vmaCreateAllocator(createInfo, pointer), "Failed to create VMA allocator");
            var5 = pointer.get(0);
        } catch (Throwable var8) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var7) {
                    var8.addSuppressed(var7);
                }
            }

            throw var8;
        }

        if (stack != null) {
            stack.close();
        }

        return var5;
    }

    private static VulkanPhysicalDevice findPhysicalDevice(final VulkanInstance instance) throws BackendCreationException {
        VkPhysicalDevice firstDevice = null;
        VkPhysicalDevice selectedDevice = null;
        MemoryStack stack = MemoryStack.stackPush();

        try {
            IntBuffer intBuffer = stack.callocInt(1);
            VulkanUtils.throwIfFailure(
                    VK12.vkEnumeratePhysicalDevices(instance.vkInstance(), intBuffer, null),
                    "Failed to get number of physical devices"
            );
            if (intBuffer.get(0) == 0) {
                throw new BackendCreationException("No Vulkan capable devices");
            }

            PointerBuffer pPhysicalDevices = stack.callocPointer(intBuffer.get(0));
            VulkanUtils.throwIfFailure(
                    VK12.vkEnumeratePhysicalDevices(instance.vkInstance(), intBuffer, pPhysicalDevices),
                    "Failed to get physical devices"
            );
            int numDevices = intBuffer.get(0);
            if (numDevices == 0) {
                throw new BackendCreationException("No Vulkan capable devices");
            }

            for (int i = 0; i < numDevices; i++) {
                if (pPhysicalDevices.get(i) != 0L) {
                    VkPhysicalDevice currentDevice = new VkPhysicalDevice(pPhysicalDevices.get(i), instance.vkInstance());
                    LOGGER.info("Found Vulkan device: {}", getDeviceName(currentDevice));
                    if (firstDevice == null) {
                        firstDevice = currentDevice;
                    }

                    if (deviceMeetsFeatureQueryRequirements(currentDevice) && isDeviceSuitable(currentDevice)) {
                        if (selectedDevice == null) {
                            selectedDevice = currentDevice;
                        } else if (isDeviceDiscrete(currentDevice) && !isDeviceDiscrete(selectedDevice)) {
                            LOGGER.info("Preferring discrete GPU: {}", getDeviceName(currentDevice));
                            selectedDevice = currentDevice;
                            break;
                        }
                    }
                }
            }
        } catch (Throwable var10) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var9) {
                    var10.addSuppressed(var9);
                }
            }

            throw var10;
        }

        if (stack != null) {
            stack.close();
        }

        if (firstDevice == null) {
            throw new BackendCreationException("No Vulkan capable devices");
        } else {
            if (selectedDevice == null) {
                throwForMissingRequrements(firstDevice);

                assert false;
            }

            return new VulkanPhysicalDevice(selectedDevice);
        }
    }

    private static boolean deviceMeetsFeatureQueryRequirements(final VkPhysicalDevice vkPhysicalDevice) {
        MemoryStack stack = MemoryStack.stackPush();

        boolean var3;
        try {
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.calloc(stack);
            VK12.vkGetPhysicalDeviceProperties(vkPhysicalDevice, properties);
            var3 = properties.apiVersion() >= VK12.VK_API_VERSION_1_1;
        } catch (Throwable var5) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var4) {
                    var5.addSuppressed(var4);
                }
            }

            throw var5;
        }

        if (stack != null) {
            stack.close();
        }

        return var3;
    }

    private static boolean isDeviceSuitable(final VkPhysicalDevice vkPhysicalDevice) throws BackendCreationException {
        boolean var17;
        try (VulkanPhysicalDevice physicalDevice = new VulkanPhysicalDevice(vkPhysicalDevice)) {
            MemoryStack stack = MemoryStack.stackPush();

            label111 : {
                boolean missingExtensions;
                try {
                    String deviceName = physicalDevice.deviceName();
                    VulkanUtils.DeviceUUID deviceUUID = new VulkanUtils.DeviceUUID(
                            physicalDevice.vkPhysicalDeviceDriverProperties().driverID(),
                            physicalDevice.vkPhysicalDeviceProperties().vendorID(),
                            physicalDevice.vkPhysicalDeviceProperties().deviceID()
                    );
                    if (!VulkanUtils.KNOWN_PROBLEMATIC_DEVICES.contains(deviceUUID)) {
                        Set<String> missingExtensionsx = physicalDevice.getMissingExtensions(REQUIRED_DEVICE_EXTENSIONS);
                        Set<VulkanFeature> requiredFeatures = requiredFeatures(physicalDevice);
                        VkPhysicalDeviceFeatures2 deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).sType$Default();

                        for (VulkanFeature requiredDeviceFeature : requiredFeatures) {
                            requiredDeviceFeature.struct().findOrCreateStructInPNextChain(deviceFeatures, stack);
                        }

                        VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, deviceFeatures);
                        boolean isSuitableDevice = true;
                        if (physicalDevice.vkPhysicalDeviceProperties().apiVersion() < VK12.VK_API_VERSION_1_2) {
                            LOGGER.warn("Device [{}] does not support Vulkan 1.2", deviceName);
                            isSuitableDevice = false;
                        }

                        if (physicalDevice.graphicsQueueFamilyAndIndex() == null) {
                            LOGGER.warn("Device [{}] does not have a graphics queue", deviceName);
                            isSuitableDevice = false;
                        }

                        if (!missingExtensionsx.isEmpty()) {
                            LOGGER.warn("Device [{}] does not support required extensions, missing: {}", deviceName, missingExtensionsx);
                            isSuitableDevice = false;
                        }

                        for (VulkanFeature requiredDeviceFeature : requiredFeatures) {
                            if (!requiredDeviceFeature.get(deviceFeatures)) {
                                LOGGER.warn("Device [{}] does not have required feature [{}]", deviceName, requiredDeviceFeature.name());
                                isSuitableDevice = false;
                            }
                        }

                        if (isSuitableDevice) {
                            LOGGER.debug("Device [{}] is suitable", deviceName);
                        }

                        var17 = isSuitableDevice;
                        break label111;
                    }

                    LOGGER.warn("Device [{}] is known to be problematic, skipping", deviceName);
                    missingExtensions = false;
                } catch (Throwable var12) {
                    if (stack != null) {
                        try {
                            stack.close();
                        } catch (Throwable var11) {
                            var12.addSuppressed(var11);
                        }
                    }

                    throw var12;
                }

                if (stack != null) {
                    stack.close();
                }

                return missingExtensions;
            }

            if (stack != null) {
                stack.close();
            }
        }

        return var17;
    }

    private static boolean isDeviceDiscrete(final VkPhysicalDevice vkPhysicalDevice) {
        MemoryStack stack = MemoryStack.stackPush();

        boolean var3;
        try {
            VkPhysicalDeviceProperties2 deviceProperties = VkPhysicalDeviceProperties2.calloc(stack).sType$Default();
            VK12.vkGetPhysicalDeviceProperties2(vkPhysicalDevice, deviceProperties);
            var3 = deviceProperties.properties().deviceType() == 2;
        } catch (Throwable var5) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var4) {
                    var5.addSuppressed(var4);
                }
            }

            throw var5;
        }

        if (stack != null) {
            stack.close();
        }

        return var3;
    }

    private static String getDeviceName(final VkPhysicalDevice vkPhysicalDevice) {
        MemoryStack stack = MemoryStack.stackPush();

        String var3;
        try {
            VkPhysicalDeviceProperties2 deviceProperties = VkPhysicalDeviceProperties2.calloc(stack).sType$Default();
            VK12.vkGetPhysicalDeviceProperties2(vkPhysicalDevice, deviceProperties);
            var3 = deviceProperties.properties().deviceNameString();
        } catch (Throwable var5) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var4) {
                    var5.addSuppressed(var4);
                }
            }

            throw var5;
        }

        if (stack != null) {
            stack.close();
        }

        return var3;
    }

    private static boolean isFeatureSupported(final VkPhysicalDevice vkPhysicalDevice, final VulkanFeature feature) {
        MemoryStack stack = MemoryStack.stackPush();

        boolean var4;
        try {
            VkPhysicalDeviceFeatures2 deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).sType$Default();
            feature.struct().findOrCreateStructInPNextChain(deviceFeatures, stack);
            VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, deviceFeatures);
            var4 = feature.get(deviceFeatures);
        } catch (Throwable var6) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var5) {
                    var6.addSuppressed(var5);
                }
            }

            throw var6;
        }

        if (stack != null) {
            stack.close();
        }

        return var4;
    }

    private static void throwForMissingRequrements(final VkPhysicalDevice vkPhysicalDevice) throws BackendCreationException {
        List<String> missingCapabilities = new ReferenceArrayList();
        if (!deviceMeetsFeatureQueryRequirements(vkPhysicalDevice)) {
            throw new BackendCreationException("Device missing capabilities: " + List.of("VULKAN_CORE_1_1"));
        } else {
            try (VulkanPhysicalDevice physicalDevice = new VulkanPhysicalDevice(vkPhysicalDevice)) {
                MemoryStack stack = MemoryStack.stackPush();

                try {
                    Set<VulkanFeature> requiredFeatures = requiredFeatures(physicalDevice);
                    VkPhysicalDeviceFeatures2 deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).sType$Default();

                    for (VulkanFeature requiredDeviceFeature : requiredFeatures) {
                        requiredDeviceFeature.struct().findOrCreateStructInPNextChain(deviceFeatures, stack);
                    }

                    VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, deviceFeatures);

                    for (VulkanFeature requiredDeviceFeature : requiredFeatures) {
                        if (!requiredDeviceFeature.get(deviceFeatures)) {
                            missingCapabilities.add(requiredDeviceFeature.name());
                        }
                    }

                    Set<String> missingExtensions = physicalDevice.getMissingExtensions(REQUIRED_DEVICE_EXTENSIONS);
                    if (!missingExtensions.isEmpty()) {
                        missingCapabilities.addAll(missingExtensions);
                    }

                    if (physicalDevice.graphicsQueueFamilyAndIndex() == null) {
                        missingCapabilities.add("COMBINED_GRAPHICS_COMPUTE_PRESENT_QUEUE");
                    }

                    if (physicalDevice.vkPhysicalDeviceProperties().apiVersion() < VK12.VK_API_VERSION_1_2) {
                        missingCapabilities.add("VULKAN_CORE_1_2");
                    }
                } catch (Throwable var10) {
                    if (stack != null) {
                        try {
                            stack.close();
                        } catch (Throwable var9) {
                            var10.addSuppressed(var9);
                        }
                    }

                    throw var10;
                }

                if (stack != null) {
                    stack.close();
                }
            }

            throw new BackendCreationException("Device missing capabilities: " + missingCapabilities);
        }
    }

    private static VkDevice createDevice(
            final Collection<String> deviceExtensions, final VulkanPhysicalDevice physicalDevice, final Set<VulkanFeature> vulkanFeatures
    ) throws BackendCreationException {
        MemoryStack stack = MemoryStack.stackPush();

        VkDevice var10;
        try {
            VkPhysicalDeviceFeatures2 deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).sType$Default();

            for (VulkanFeature requiredDeviceFeature : vulkanFeatures) {
                requiredDeviceFeature.set(deviceFeatures, true, stack);
            }

            Int2IntMap queuesToCreate = physicalDevice.queueFamilyCreateInfoMap();
            Buffer queueCreationInfo = VkDeviceQueueCreateInfo.calloc(queuesToCreate.size(), stack);
            ObjectIterator enabledExtensionsBuffer = queuesToCreate.int2IntEntrySet().iterator();

            while (enabledExtensionsBuffer.hasNext()) {
                Entry familyCount = (Entry) enabledExtensionsBuffer.next();
                queueCreationInfo.sType$Default();
                queueCreationInfo.queueFamilyIndex(familyCount.getIntKey());
                queueCreationInfo.pQueuePriorities(stack.callocFloat(familyCount.getIntValue()));
                queueCreationInfo.position(queueCreationInfo.position() + 1);
            }

            queueCreationInfo.position(0);
            PointerBuffer enabledExtensionsBufferx = stack.callocPointer(deviceExtensions.size());

            for (String name : deviceExtensions) {
                enabledExtensionsBufferx.put(stack.UTF8(name));
            }

            enabledExtensionsBufferx.flip();
            VkDeviceCreateInfo deviceCreateInfo = VkDeviceCreateInfo.calloc(stack).sType$Default();
            deviceCreateInfo.pNext(deviceFeatures.pNext());
            deviceCreateInfo.pQueueCreateInfos(queueCreationInfo);
            deviceCreateInfo.ppEnabledExtensionNames(enabledExtensionsBufferx);
            deviceCreateInfo.pEnabledFeatures(deviceFeatures.features());
            PointerBuffer pointer = stack.callocPointer(1);
            VulkanHooks.beforeCreateDevice(physicalDevice.vkPhysicalDevice(), deviceCreateInfo, stack);
            VulkanUtils.throwIfFailure(
                    SlipstreamMac.createDevice(physicalDevice.vkPhysicalDevice(), deviceCreateInfo, pointer),
                    "Failed to create device"
            );
            var10 = new VkDevice(pointer.get(0), physicalDevice.vkPhysicalDevice(), deviceCreateInfo);
        } catch (Throwable var12) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var11) {
                    var12.addSuppressed(var11);
                }
            }

            throw var12;
        }

        if (stack != null) {
            stack.close();
        }

        return var10;
    }
}
