package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.VmaPolicy
import org.polyfrost.polydium.client.perf.VulkanHooks
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.compat.CwbBorderlessPresent
import com.mojang.blaze3d.GLFWErrorCapture
import com.mojang.blaze3d.shaders.GpuDebugOptions
import com.mojang.renderpearl.api.pipeline.ShaderSource
import com.mojang.renderpearl.api.device.BackendCreationException
import com.mojang.renderpearl.api.device.GpuBackend
import com.mojang.renderpearl.api.device.GpuDevice
import org.polyfrost.polydium.vulkan.checkpoints.AmdCheckpointExtension
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension
import org.polyfrost.polydium.vulkan.checkpoints.NoopCheckpointExtension
import org.polyfrost.polydium.vulkan.checkpoints.NvidiaCheckpointExtension
import org.polyfrost.polydium.vulkan.init.VulkanFeature
import org.polyfrost.polydium.vulkan.init.VulkanPNextStruct
import com.mojang.logging.LogUtils
import it.unimi.dsi.fastutil.ints.Int2IntMap
import it.unimi.dsi.fastutil.ints.Int2IntMap.Entry
import it.unimi.dsi.fastutil.objects.ObjectIterator
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet
import it.unimi.dsi.fastutil.objects.ReferenceArrayList
import java.nio.IntBuffer
import java.util.Locale
import org.lwjgl.PointerBuffer
import org.lwjgl.glfw.GLFW
import org.lwjgl.glfw.GLFWVulkan
import org.lwjgl.system.MemoryStack
import org.lwjgl.util.shaderc.Shaderc
import org.lwjgl.util.vma.Vma
import org.lwjgl.util.vma.VmaAllocatorCreateInfo
import org.lwjgl.util.vma.VmaVulkanFunctions
import org.lwjgl.vulkan.VK
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkDeviceCreateInfo
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo
import org.lwjgl.vulkan.VkPhysicalDevice
import org.lwjgl.vulkan.VkPhysicalDeviceDynamicRenderingFeatures
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2
import org.lwjgl.vulkan.VkPhysicalDeviceIndexTypeUint8FeaturesEXT
import org.lwjgl.vulkan.VkPhysicalDevicePipelineRobustnessFeaturesEXT
import org.lwjgl.vulkan.EXTIndexTypeUint8
import org.lwjgl.vulkan.EXTPipelineRobustness
import org.lwjgl.vulkan.VkPhysicalDeviceMultiDrawFeaturesEXT
import org.lwjgl.vulkan.VkPhysicalDevicePortabilitySubsetFeaturesKHR
import org.lwjgl.vulkan.VkPhysicalDeviceProperties
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2
import org.lwjgl.vulkan.VkPhysicalDeviceSynchronization2Features
import org.lwjgl.vulkan.VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Features
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo.Buffer
import org.slf4j.Logger

class VulkanBackend : GpuBackend {
    override fun getName(): String = "Vulkan"

    override fun setWindowHints() {
        GLFW.glfwWindowHint(139265, 0)
    }

    // the game passes null when GLFW reported no error, even though the parameter is declared non-null
    @Suppress("SENSELESS_COMPARISON")
    override fun handleWindowCreationErrors(error: GLFWErrorCapture.Error) {
        if (error != null) {
            throw BackendCreationException(String.format(Locale.ROOT, "GLFW_ERROR: 0x%X", error.error))
        } else {
            throw BackendCreationException("Failed to create window for Vulkan")
        }
    }

    override fun createDevice(
        window: Long, defaultShaderSource: ShaderSource, debugOptions: GpuDebugOptions
    ): GpuDevice {
        try {
            return this.createDeviceChecked(window, defaultShaderSource, debugOptions)
        } catch (e: BackendCreationException) {
            throw IllegalStateException(e)
        }
    }

    private fun createDeviceChecked(
        window: Long, defaultShaderSource: ShaderSource, debugOptions: GpuDebugOptions
    ): GpuDevice {
        if (!isVulkanLoaderAvailable()) {
            throw BackendCreationException("Vulkan loader library is missing")
        } else if (!GLFWVulkan.glfwVulkanSupported()) {
            throw BackendCreationException("Vulkan is not supported")
        } else {
            val deviceExtensions = HashSet<String>(REQUIRED_DEVICE_EXTENSIONS)
            var instance: VulkanInstance? = null
            var physicalDevice: VulkanPhysicalDevice? = null
            var device: VkDevice? = null
            var vma = 0L
            var checkpointExtension: CheckpointExtension = NoopCheckpointExtension.INSTANCE

            try {
                val renderdocAttached = "1" == System.getenv("ENABLE_VULKAN_RENDERDOC_CAPTURE")
                instance = VulkanInstance(debugOptions.logLevel, debugOptions.useLabels || renderdocAttached, java.lang.Boolean.getBoolean("polydium.vulkan.validation"))
                val foundDevice = findPhysicalDevice(instance)
                physicalDevice = foundDevice
                val enabledFeatures = ObjectOpenHashSet<VulkanFeature>(requiredFeatures(physicalDevice))
                if (physicalDevice.hasDeviceExtension("VK_KHR_portability_subset")) {
                    deviceExtensions.add("VK_KHR_portability_subset")
                    for (feature in OPENGL_PORTABILITY_FEATURES) {
                        if (isFeatureSupported(physicalDevice.vkPhysicalDevice(), feature)) enabledFeatures.add(feature)
                    }
                }

                if (!FORCE_LEGACY && physicalDevice.hasDeviceExtension("VK_KHR_synchronization2")
                    && isFeatureSupported(physicalDevice.vkPhysicalDevice(), SYNC2_FEATURE)) {
                    deviceExtensions.add("VK_KHR_synchronization2")
                    enabledFeatures.add(SYNC2_FEATURE)
                }

                //? if >= 26.1 {
                if (CHECKPOINTS && !deviceExtensions.contains("VK_KHR_synchronization2")) {
                    LOGGER.warn("Vulkan checkpoints need synchronization2, disabling them")
                } else
                //?}
                    if (CHECKPOINTS && physicalDevice.hasDeviceExtension("VK_AMD_buffer_marker")) {
                        deviceExtensions.add("VK_AMD_buffer_marker")
                        checkpointExtension = AmdCheckpointExtension()
                    } else if (CHECKPOINTS && physicalDevice.hasDeviceExtension("VK_NV_device_diagnostic_checkpoints")) {
                        deviceExtensions.add("VK_NV_device_diagnostic_checkpoints")
                        checkpointExtension = NvidiaCheckpointExtension()
                    }

                if (physicalDevice.hasDeviceExtension("VK_EXT_multi_draw") && isFeatureSupported(physicalDevice.vkPhysicalDevice(), MULTI_DRAW_FEATURE)) {
                    deviceExtensions.add("VK_EXT_multi_draw")
                    enabledFeatures.add(MULTI_DRAW_FEATURE)
                }

                if (!FORCE_LEGACY && physicalDevice.hasDeviceExtension("VK_KHR_dynamic_rendering")
                    && isFeatureSupported(physicalDevice.vkPhysicalDevice(), DYNAMIC_RENDERING_FEATURE)) {
                    deviceExtensions.add("VK_KHR_dynamic_rendering")
                    enabledFeatures.add(DYNAMIC_RENDERING_FEATURE)
                }

                if (!FORCE_LEGACY && physicalDevice.hasDeviceExtension("VK_KHR_push_descriptor")) {
                    deviceExtensions.add("VK_KHR_push_descriptor")
                }

                if (isFeatureSupported(physicalDevice.vkPhysicalDevice(), WIREFRAME_FEATURE)) {
                    enabledFeatures.add(WIREFRAME_FEATURE)
                }

                for (feature in OPENGL_FEATURES) {
                    if (isFeatureSupported(physicalDevice.vkPhysicalDevice(), feature)) enabledFeatures.add(feature)
                }

                if (physicalDevice.hasDeviceExtension("VK_EXT_pipeline_robustness") && isFeatureSupported(physicalDevice.vkPhysicalDevice(), PIPELINE_ROBUSTNESS_FEATURE)) {
                    deviceExtensions.add("VK_EXT_pipeline_robustness")
                    enabledFeatures.add(PIPELINE_ROBUSTNESS_FEATURE)
                }

                if (physicalDevice.hasDeviceExtension("VK_EXT_index_type_uint8") && isFeatureSupported(physicalDevice.vkPhysicalDevice(), INDEX_TYPE_UINT8_FEATURE)) {
                    deviceExtensions.add("VK_EXT_index_type_uint8")
                    enabledFeatures.add(INDEX_TYPE_UINT8_FEATURE)
                }

                CwbBorderlessPresent.enableDeviceExtension(deviceExtensions, physicalDevice.hasDeviceExtension(CwbBorderlessPresent.DEVICE_EXTENSION))
                device = createDevice(deviceExtensions, physicalDevice, enabledFeatures)
                vma = createVma(device)
            } catch (var15: BackendCreationException) {
                if (vma != 0L) {
                    Vma.vmaDestroyAllocator(vma)
                }

                if (device != null) {
                    VK12.vkDestroyDevice(device, null)
                }
                if (physicalDevice != null) {
                    physicalDevice.close()
                }
                if (instance != null) {
                    instance.close()
                }
                throw var15
            }

            VulkanActive.window = window
            val vulkanDevice = VulkanDevice(defaultShaderSource, instance, physicalDevice, deviceExtensions, device, vma, checkpointExtension)
            LOGGER.info(
                "Vulkan on {} using {}, {} and {}",
                physicalDevice.deviceName(),
                if (vulkanDevice.dynamicRendering()) "dynamic rendering" else "render passes",
                if (vulkanDevice.pushDescriptors()) "push descriptors" else "descriptor sets",
                if (VulkanSync.sync2) "synchronization2" else "legacy barriers"
            )
            vulkanDevice.initSurface(window)
            //? if >= 26.1 {
            return GpuDevice(vulkanDevice)
            //?} else {
            /*return vulkanDevice
            *///?}
        }
    }

    private fun createVma(vkDevice: VkDevice): Long {
        val stack = MemoryStack.stackPush()

        val var5: Long
        try {
            val vmaVulkanFunctions = VmaVulkanFunctions.calloc(stack).set(vkDevice.physicalDevice.instance, vkDevice)
            val createInfo = VmaAllocatorCreateInfo.calloc(stack)
                .instance(vkDevice.physicalDevice.instance)
                .vulkanApiVersion(VK12.VK_API_VERSION_1_2)
                .device(vkDevice)
                .physicalDevice(vkDevice.physicalDevice)
                .preferredLargeHeapBlockSize(VmaPolicy.BLOCK_BYTES)
                .pVulkanFunctions(vmaVulkanFunctions)
            val pointer = stack.callocPointer(1)
            VulkanUtils.throwIfFailure(Vma.vmaCreateAllocator(createInfo, pointer), "Failed to create VMA allocator")
            var5 = pointer.get(0)
        } finally {
            stack.close()
        }

        return var5
    }

    private fun isFeatureSupported(vkPhysicalDevice: VkPhysicalDevice, feature: VulkanFeature): Boolean {
        val stack = MemoryStack.stackPush()

        val var4: Boolean
        try {
            val deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).`sType$Default`()
            feature.struct().findOrCreateStructInPNextChain(deviceFeatures, stack)
            VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, deviceFeatures)
            var4 = feature.get(deviceFeatures)
        } finally {
            stack.close()
        }

        return var4
    }

    private fun createDevice(
        deviceExtensions: Collection<String>, physicalDevice: VulkanPhysicalDevice, vulkanFeatures: Set<VulkanFeature>
    ): VkDevice {
        val stack = MemoryStack.stackPush()

        val var10: VkDevice
        try {
            val deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).`sType$Default`()

            for (requiredDeviceFeature in vulkanFeatures) {
                requiredDeviceFeature.set(deviceFeatures, true, stack)
            }

            val queuesToCreate = physicalDevice.queueFamilyCreateInfoMap()
            val queueCreationInfo = VkDeviceQueueCreateInfo.calloc(queuesToCreate.size, stack)
            val enabledExtensionsBuffer = queuesToCreate.int2IntEntrySet().iterator()

            while (enabledExtensionsBuffer.hasNext()) {
                val familyCount = enabledExtensionsBuffer.next()
                queueCreationInfo.`sType$Default`()
                queueCreationInfo.queueFamilyIndex(familyCount.intKey)
                queueCreationInfo.pQueuePriorities(stack.callocFloat(familyCount.intValue))
                queueCreationInfo.position(queueCreationInfo.position() + 1)
            }

            queueCreationInfo.position(0)
            val enabledExtensionsBufferx = stack.callocPointer(deviceExtensions.size)

            for (name in deviceExtensions) {
                enabledExtensionsBufferx.put(stack.UTF8(name))
            }

            enabledExtensionsBufferx.flip()
            val deviceCreateInfo = VkDeviceCreateInfo.calloc(stack).`sType$Default`()
            deviceCreateInfo.pNext(deviceFeatures.pNext())
            deviceCreateInfo.pQueueCreateInfos(queueCreationInfo)
            deviceCreateInfo.ppEnabledExtensionNames(enabledExtensionsBufferx)
            deviceCreateInfo.pEnabledFeatures(deviceFeatures.features())
            val pointer = stack.callocPointer(1)
            VulkanHooks.beforeCreateDevice(physicalDevice.vkPhysicalDevice(), deviceCreateInfo, stack)
            VulkanUtils.throwIfFailure(
                SlipstreamMac.createDevice(physicalDevice.vkPhysicalDevice(), deviceCreateInfo, pointer),
                "Failed to create device"
            )
            var10 = VkDevice(pointer.get(0), physicalDevice.vkPhysicalDevice(), deviceCreateInfo)
        } finally {
            stack.close()
        }

        return var10
    }

    companion object {
        private val LOGGER = LogUtils.getLogger()

        // 26.4-snapshot-1 dropped VK_KHR_dynamic_rendering and VK_KHR_push_descriptor; both are still used when present
        @JvmField val REQUIRED_DEVICE_EXTENSIONS: Set<String> = setOf("VK_EXT_vertex_attribute_divisor", "VK_KHR_swapchain")

        // Forces the render pass / descriptor set fallback on capable hardware, for testing
        private val FORCE_LEGACY = java.lang.Boolean.getBoolean("polydium.vulkan.legacyRenderPasses")

        private val CHECKPOINTS = java.lang.Boolean.getBoolean("polydium.vulkan.checkpoints")

        @JvmField val VK10_FEATURES_STRUCT = VulkanPNextStruct(1000059000, VkPhysicalDeviceProperties2.SIZEOF)

        @JvmField val VK11_FEATURES_STRUCT = VulkanPNextStruct(49, VkPhysicalDeviceVulkan11Features.SIZEOF)

        @JvmField val VK12_FEATURES_STRUCT = VulkanPNextStruct(51, VkPhysicalDeviceVulkan12Features.SIZEOF)

        @JvmField val SYNC2_FEATURES_STRUCT = VulkanPNextStruct(1000314007, VkPhysicalDeviceSynchronization2Features.SIZEOF)

        @JvmField val DYNAMIC_RENDERING_FEATURES_STRUCT = VulkanPNextStruct(1000044003, VkPhysicalDeviceDynamicRenderingFeatures.SIZEOF)

        @JvmField val VERTEX_ATTRIB_DIVISOR_FEATURES_STRUCT = VulkanPNextStruct(
            1000190002, VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT.SIZEOF
        )

        @JvmField val MULTI_DRAW_FEATURES_STRUCT = VulkanPNextStruct(1000392000, VkPhysicalDeviceMultiDrawFeaturesEXT.SIZEOF)

        @JvmField val REQUIRED_DEVICE_FEATURES: Set<VulkanFeature> = setOf(VulkanFeature(VK10_FEATURES_STRUCT, "multiDrawIndirect", VkPhysicalDeviceFeatures.MULTIDRAWINDIRECT.toLong()), VulkanFeature(VK10_FEATURES_STRUCT, "drawIndirectFirstInstance", VkPhysicalDeviceFeatures.DRAWINDIRECTFIRSTINSTANCE.toLong()), VulkanFeature(VK10_FEATURES_STRUCT, "samplerAnisotropy", VkPhysicalDeviceFeatures.SAMPLERANISOTROPY.toLong()), VulkanFeature(VK11_FEATURES_STRUCT, "shaderDrawParameters", VkPhysicalDeviceVulkan11Features.SHADERDRAWPARAMETERS.toLong()), VulkanFeature(VK12_FEATURES_STRUCT, "timelineSemaphore", VkPhysicalDeviceVulkan12Features.TIMELINESEMAPHORE.toLong()), VulkanFeature(VK12_FEATURES_STRUCT, "hostQueryReset", VkPhysicalDeviceVulkan12Features.HOSTQUERYRESET.toLong()), VulkanFeature(
            VERTEX_ATTRIB_DIVISOR_FEATURES_STRUCT,
            "vertexAttributeInstanceRateDivisor",
            VkPhysicalDeviceVertexAttributeDivisorFeaturesEXT.VERTEXATTRIBUTEINSTANCERATEDIVISOR.toLong()
        ))

        private val DYNAMIC_RENDERING_FEATURE = VulkanFeature(
            DYNAMIC_RENDERING_FEATURES_STRUCT, "dynamicRendering", VkPhysicalDeviceDynamicRenderingFeatures.DYNAMICRENDERING.toLong()
        )

        private val SYNC2_FEATURE = VulkanFeature(
            SYNC2_FEATURES_STRUCT, "synchronization2", VkPhysicalDeviceSynchronization2Features.SYNCHRONIZATION2.toLong()
        )

        private val MULTI_DRAW_FEATURE = VulkanFeature(
            MULTI_DRAW_FEATURES_STRUCT, "multiDraw", VkPhysicalDeviceMultiDrawFeaturesEXT.MULTIDRAW.toLong()
        )

        @JvmField val PORTABILITY_SUBSET_FEATURES_STRUCT = VulkanPNextStruct(
            1000163000, VkPhysicalDevicePortabilitySubsetFeaturesKHR.SIZEOF
        )

        private val TRIANGLE_FANS_FEATURE = VulkanFeature(
            PORTABILITY_SUBSET_FEATURES_STRUCT, "triangleFans", VkPhysicalDevicePortabilitySubsetFeaturesKHR.TRIANGLEFANS.toLong()
        )

        private val WIREFRAME_FEATURE = VulkanFeature(
            VK10_FEATURES_STRUCT, "fillModeNonSolid", VkPhysicalDeviceFeatures.FILLMODENONSOLID.toLong()
        )

        /**
         * What raw OpenGL calls of mods can need beyond what the game uses. None of them cost anything while unused.
         */
        private val OPENGL_FEATURES = mapOf(
            "depthClamp" to VkPhysicalDeviceFeatures.DEPTHCLAMP,
            "dualSrcBlend" to VkPhysicalDeviceFeatures.DUALSRCBLEND,
            "fragmentStoresAndAtomics" to VkPhysicalDeviceFeatures.FRAGMENTSTORESANDATOMICS,
            "geometryShader" to VkPhysicalDeviceFeatures.GEOMETRYSHADER,
            "imageCubeArray" to VkPhysicalDeviceFeatures.IMAGECUBEARRAY,
            "independentBlend" to VkPhysicalDeviceFeatures.INDEPENDENTBLEND,
            "largePoints" to VkPhysicalDeviceFeatures.LARGEPOINTS,
            "logicOp" to VkPhysicalDeviceFeatures.LOGICOP,
            "occlusionQueryPrecise" to VkPhysicalDeviceFeatures.OCCLUSIONQUERYPRECISE,
            "shaderClipDistance" to VkPhysicalDeviceFeatures.SHADERCLIPDISTANCE,
            "shaderCullDistance" to VkPhysicalDeviceFeatures.SHADERCULLDISTANCE,
            "shaderFloat64" to VkPhysicalDeviceFeatures.SHADERFLOAT64,
            "shaderInt64" to VkPhysicalDeviceFeatures.SHADERINT64,
            "shaderSampledImageArrayDynamicIndexing" to VkPhysicalDeviceFeatures.SHADERSAMPLEDIMAGEARRAYDYNAMICINDEXING,
            "shaderStorageBufferArrayDynamicIndexing" to VkPhysicalDeviceFeatures.SHADERSTORAGEBUFFERARRAYDYNAMICINDEXING,
            "shaderTessellationAndGeometryPointSize" to VkPhysicalDeviceFeatures.SHADERTESSELLATIONANDGEOMETRYPOINTSIZE,
            "shaderStorageImageExtendedFormats" to VkPhysicalDeviceFeatures.SHADERSTORAGEIMAGEEXTENDEDFORMATS,
            "shaderStorageImageWriteWithoutFormat" to VkPhysicalDeviceFeatures.SHADERSTORAGEIMAGEWRITEWITHOUTFORMAT,
            "shaderUniformBufferArrayDynamicIndexing" to VkPhysicalDeviceFeatures.SHADERUNIFORMBUFFERARRAYDYNAMICINDEXING,
            "vertexPipelineStoresAndAtomics" to VkPhysicalDeviceFeatures.VERTEXPIPELINESTORESANDATOMICS,
            "wideLines" to VkPhysicalDeviceFeatures.WIDELINES,
        ).map { (name, offset) -> VulkanFeature(VK10_FEATURES_STRUCT, name, offset.toLong()) } +
            VulkanFeature(VK12_FEATURES_STRUCT, "drawIndirectCount", VkPhysicalDeviceVulkan12Features.DRAWINDIRECTCOUNT.toLong())

        /**
         * What other Vulkan drivers always have.
         */
        private val OPENGL_PORTABILITY_FEATURES = mapOf(
            "constantAlphaColorBlendFactors" to VkPhysicalDevicePortabilitySubsetFeaturesKHR.CONSTANTALPHACOLORBLENDFACTORS,
            "imageView2DOn3DImage" to VkPhysicalDevicePortabilitySubsetFeaturesKHR.IMAGEVIEW2DON3DIMAGE,
            "imageViewFormatSwizzle" to VkPhysicalDevicePortabilitySubsetFeaturesKHR.IMAGEVIEWFORMATSWIZZLE,
            "mutableComparisonSamplers" to VkPhysicalDevicePortabilitySubsetFeaturesKHR.MUTABLECOMPARISONSAMPLERS,
            "pointPolygons" to VkPhysicalDevicePortabilitySubsetFeaturesKHR.POINTPOLYGONS,
            "samplerMipLodBias" to VkPhysicalDevicePortabilitySubsetFeaturesKHR.SAMPLERMIPLODBIAS,
            "separateStencilMaskRef" to VkPhysicalDevicePortabilitySubsetFeaturesKHR.SEPARATESTENCILMASKREF,
        ).map { (name, offset) -> VulkanFeature(PORTABILITY_SUBSET_FEATURES_STRUCT, name, offset.toLong()) }

        // OpenGL drivers forgive reads past the end of a buffer, and only the pipelines of mods should pay for that
        private val PIPELINE_ROBUSTNESS_FEATURE = VulkanFeature(
            VulkanPNextStruct(EXTPipelineRobustness.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PIPELINE_ROBUSTNESS_FEATURES_EXT, VkPhysicalDevicePipelineRobustnessFeaturesEXT.SIZEOF),
            "pipelineRobustness", VkPhysicalDevicePipelineRobustnessFeaturesEXT.PIPELINEROBUSTNESS.toLong()
        )

        private val INDEX_TYPE_UINT8_FEATURE = VulkanFeature(
            VulkanPNextStruct(EXTIndexTypeUint8.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_INDEX_TYPE_UINT8_FEATURES_EXT, VkPhysicalDeviceIndexTypeUint8FeaturesEXT.SIZEOF),
            "indexTypeUint8", VkPhysicalDeviceIndexTypeUint8FeaturesEXT.INDEXTYPEUINT8.toLong()
        )

        private fun requiredFeatures(physicalDevice: VulkanPhysicalDevice): Set<VulkanFeature> {
            if (!physicalDevice.hasDeviceExtension("VK_KHR_portability_subset")) {
                return REQUIRED_DEVICE_FEATURES
            }

            val features = ObjectOpenHashSet<VulkanFeature>(REQUIRED_DEVICE_FEATURES)
            features.add(TRIANGLE_FANS_FEATURE)
            return features
        }

        private fun isVulkanLoaderAvailable(): Boolean {
            try {
                VK.getFunctionProvider()
                return true
            } catch (ignored: Throwable) {
                return false
            }
        }

        private fun loadNativeLibraries(): BackendCreationException? {
            try {
                Shaderc.getLibrary()
            } catch (t: Throwable) {
                return BackendCreationException("Failed to load shaderc: $t")
            }

            try {
                Vma.vmaDestroyAllocator(0L)
            } catch (ignored: NullPointerException) {
                // LWJGL refuses the null allocator, but only once the library has loaded
            } catch (t: Throwable) {
                return BackendCreationException("Failed to load vma: $t")
            }

            return null
        }

        @JvmStatic fun checkBackendAvailable(): BackendCreationException? {
            if (!isVulkanLoaderAvailable()) {
                return BackendCreationException("Vulkan loader library is missing")
            }

            val nativeFailure = loadNativeLibraries()
            if (nativeFailure != null) {
                return nativeFailure
            } else if (!GLFWVulkan.glfwVulkanSupported()) {
                return BackendCreationException("Vulkan is not supported")
            } else {
                try {
                    val instance = VulkanInstance(0, false, false)
                    try {
                        findPhysicalDevice(instance).close()
                    } finally {
                        instance.close()
                    }
                    return null
                } catch (var8: BackendCreationException) {
                    return var8
                }
            }
        }

        private fun findPhysicalDevice(instance: VulkanInstance): VulkanPhysicalDevice {
            var firstDevice: VkPhysicalDevice? = null
            var selectedDevice: VkPhysicalDevice? = null
            val stack = MemoryStack.stackPush()

            try {
                val intBuffer = stack.callocInt(1)
                VulkanUtils.throwIfFailure(
                    VK12.vkEnumeratePhysicalDevices(instance.vkInstance(), intBuffer, null),
                    "Failed to get number of physical devices"
                )
                if (intBuffer.get(0) == 0) {
                    throw BackendCreationException("No Vulkan capable devices")
                }

                val pPhysicalDevices = stack.callocPointer(intBuffer.get(0))
                VulkanUtils.throwIfFailure(
                    VK12.vkEnumeratePhysicalDevices(instance.vkInstance(), intBuffer, pPhysicalDevices),
                    "Failed to get physical devices"
                )
                val numDevices = intBuffer.get(0)
                if (numDevices == 0) {
                    throw BackendCreationException("No Vulkan capable devices")
                }

                val allowCpuDevices = System.getProperty("renderpearl.vulkan.allowcpudevice") != null
                for (i in 0 until numDevices) {
                    if (pPhysicalDevices.get(i) != 0L) {
                        val currentDevice = VkPhysicalDevice(pPhysicalDevices.get(i), instance.vkInstance())
                        LOGGER.info("Found Vulkan device: {}", getDeviceName(currentDevice))
                        if (!allowCpuDevices && deviceType(currentDevice) == VK12.VK_PHYSICAL_DEVICE_TYPE_CPU) {
                            LOGGER.info("Skipping CPU device: {}", getDeviceName(currentDevice))
                            continue
                        }
                        if (firstDevice == null) {
                            firstDevice = currentDevice
                        }

                        if (deviceMeetsFeatureQueryRequirements(currentDevice) && isDeviceSuitable(currentDevice)) {
                            if (selectedDevice == null) {
                                selectedDevice = currentDevice
                            } else if (isDeviceDiscrete(currentDevice) && !isDeviceDiscrete(selectedDevice)) {
                                LOGGER.info("Preferring discrete GPU: {}", getDeviceName(currentDevice))
                                selectedDevice = currentDevice
                                break
                            }
                        }
                    }
                }
            } finally {
                stack.close()
            }

            if (firstDevice == null) {
                throw BackendCreationException("No Vulkan capable devices")
            } else {
                return VulkanPhysicalDevice(selectedDevice ?: throwForMissingRequrements(firstDevice))
            }
        }

        private fun deviceMeetsFeatureQueryRequirements(vkPhysicalDevice: VkPhysicalDevice): Boolean {
            val stack = MemoryStack.stackPush()

            val var3: Boolean
            try {
                val properties = VkPhysicalDeviceProperties.calloc(stack)
                VK12.vkGetPhysicalDeviceProperties(vkPhysicalDevice, properties)
                var3 = properties.apiVersion() >= VK12.VK_API_VERSION_1_1
            } finally {
                stack.close()
            }

            return var3
        }

        private fun isDeviceSuitable(vkPhysicalDevice: VkPhysicalDevice): Boolean {
            val physicalDevice = VulkanPhysicalDevice(vkPhysicalDevice)
            try {
                val stack = MemoryStack.stackPush()

                try {
                    val deviceName = physicalDevice.deviceName()
                    val deviceUUID = VulkanUtils.DeviceUUID(
                        physicalDevice.vkPhysicalDeviceDriverProperties().driverID(),
                        physicalDevice.vkPhysicalDeviceProperties().vendorID(),
                        physicalDevice.vkPhysicalDeviceProperties().deviceID()
                    )
                    if (!VulkanUtils.KNOWN_PROBLEMATIC_DEVICES.contains(deviceUUID)) {
                        val missingExtensionsx = physicalDevice.getMissingExtensions(REQUIRED_DEVICE_EXTENSIONS)
                        val requiredFeatures = requiredFeatures(physicalDevice)
                        val deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).`sType$Default`()

                        for (requiredDeviceFeature in requiredFeatures) {
                            requiredDeviceFeature.struct().findOrCreateStructInPNextChain(deviceFeatures, stack)
                        }

                        VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, deviceFeatures)
                        var isSuitableDevice = true
                        if (physicalDevice.vkPhysicalDeviceProperties().apiVersion() < VK12.VK_API_VERSION_1_2) {
                            LOGGER.warn("Device [{}] does not support Vulkan 1.2", deviceName)
                            isSuitableDevice = false
                        }

                        if (physicalDevice.graphicsQueueFamilyAndIndex() == null) {
                            LOGGER.warn("Device [{}] does not have a graphics queue", deviceName)
                            isSuitableDevice = false
                        }

                        if (!missingExtensionsx.isEmpty()) {
                            LOGGER.warn("Device [{}] does not support required extensions, missing: {}", deviceName, missingExtensionsx)
                            isSuitableDevice = false
                        }

                        for (requiredDeviceFeature in requiredFeatures) {
                            if (!requiredDeviceFeature.get(deviceFeatures)) {
                                LOGGER.warn("Device [{}] does not have required feature [{}]", deviceName, requiredDeviceFeature.name())
                                isSuitableDevice = false
                            }
                        }

                        if (isSuitableDevice) {
                            LOGGER.debug("Device [{}] is suitable", deviceName)
                        }

                        return isSuitableDevice
                    }

                    LOGGER.warn("Device [{}] is known to be problematic, skipping", deviceName)
                    return false
                } finally {
                    stack.close()
                }
            } finally {
                physicalDevice.close()
            }
        }

        private fun isDeviceDiscrete(vkPhysicalDevice: VkPhysicalDevice): Boolean = deviceType(vkPhysicalDevice) == VK12.VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU

        private fun deviceType(vkPhysicalDevice: VkPhysicalDevice): Int {
            val stack = MemoryStack.stackPush()

            val var3: Int
            try {
                val deviceProperties = VkPhysicalDeviceProperties2.calloc(stack).`sType$Default`()
                VK12.vkGetPhysicalDeviceProperties2(vkPhysicalDevice, deviceProperties)
                var3 = deviceProperties.properties().deviceType()
            } finally {
                stack.close()
            }

            return var3
        }

        private fun getDeviceName(vkPhysicalDevice: VkPhysicalDevice): String {
            val stack = MemoryStack.stackPush()

            val var3: String
            try {
                val deviceProperties = VkPhysicalDeviceProperties2.calloc(stack).`sType$Default`()
                VK12.vkGetPhysicalDeviceProperties2(vkPhysicalDevice, deviceProperties)
                var3 = deviceProperties.properties().deviceNameString()
            } finally {
                stack.close()
            }

            return var3
        }

        private fun throwForMissingRequrements(vkPhysicalDevice: VkPhysicalDevice): Nothing {
            val missingCapabilities = ReferenceArrayList<String>()
            if (!deviceMeetsFeatureQueryRequirements(vkPhysicalDevice)) {
                throw BackendCreationException("Device missing capabilities: ${listOf("VULKAN_CORE_1_1")}")
            } else {
                val physicalDevice = VulkanPhysicalDevice(vkPhysicalDevice)
                try {
                    val stack = MemoryStack.stackPush()

                    try {
                        val requiredFeatures = requiredFeatures(physicalDevice)
                        val deviceFeatures = VkPhysicalDeviceFeatures2.calloc(stack).`sType$Default`()

                        for (requiredDeviceFeature in requiredFeatures) {
                            requiredDeviceFeature.struct().findOrCreateStructInPNextChain(deviceFeatures, stack)
                        }

                        VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, deviceFeatures)

                        for (requiredDeviceFeature in requiredFeatures) {
                            if (!requiredDeviceFeature.get(deviceFeatures)) {
                                missingCapabilities.add(requiredDeviceFeature.name())
                            }
                        }

                        val missingExtensions = physicalDevice.getMissingExtensions(REQUIRED_DEVICE_EXTENSIONS)
                        if (!missingExtensions.isEmpty()) {
                            missingCapabilities.addAll(missingExtensions)
                        }

                        if (physicalDevice.graphicsQueueFamilyAndIndex() == null) {
                            missingCapabilities.add("COMBINED_GRAPHICS_COMPUTE_PRESENT_QUEUE")
                        }

                        if (physicalDevice.vkPhysicalDeviceProperties().apiVersion() < VK12.VK_API_VERSION_1_2) {
                            missingCapabilities.add("VULKAN_CORE_1_2")
                        }
                    } finally {
                        stack.close()
                    }
                } finally {
                    physicalDevice.close()
                }

                throw BackendCreationException("Device missing capabilities: $missingCapabilities")
            }
        }
    }
}
