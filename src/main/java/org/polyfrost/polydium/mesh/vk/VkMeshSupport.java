/*
 * Feature-set declaration and device read-back follow Meshelium (https://github.com/ajz811/Meshelium),
 * versions/mc26.3/common/src/main/java/com/deds/meshelium/vk/MeshShaderFeatureSets.java
 * Copyright (C) 2026 Ded811
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.vk;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanPhysicalDevice;
import com.mojang.renderpearl.backend.vulkan.init.VulkanFeature;
import com.mojang.renderpearl.backend.vulkan.init.VulkanPNextStruct;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanPhysicalDevice;
import org.polyfrost.polydium.vulkan.init.VulkanFeature;
import org.polyfrost.polydium.vulkan.init.VulkanPNextStruct;
*///?}
//? if >= 26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanFeatureSets;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
//?} else if >= 26.2 {
/*import com.mojang.blaze3d.vulkan.VulkanBackend;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
*///?} else {
/*import org.polyfrost.polydium.vulkan.VulkanBackend;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
*///?}
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTMemoryBudget;
import org.lwjgl.vulkan.EXTMeshShader;
import org.lwjgl.vulkan.NVRepresentativeFragmentTest;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VkMemoryHeap;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryBudgetPropertiesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceMeshShaderFeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceMeshShaderPropertiesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceRepresentativeFragmentTestFeaturesNV;
import org.lwjgl.vulkan.VkQueueFamilyProperties;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.MeshTerrainMixinPlugin;
import org.polyfrost.polydium.mesh.Nvidium;

import java.nio.IntBuffer;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class VkMeshSupport {
    //? if >= 26.3 {
    private static final VulkanPNextStruct MESH_FEATURES = new VulkanPNextStruct(VkPhysicalDeviceMeshShaderFeaturesEXT.class);
    private static final VulkanPNextStruct REPRESENTATIVE_FEATURES = new VulkanPNextStruct(VkPhysicalDeviceRepresentativeFragmentTestFeaturesNV.class);
    public static final List<VulkanFeature> MESH_FEATURE_LIST = List.of(new VulkanFeature(MESH_FEATURES, "taskShader"), new VulkanFeature(MESH_FEATURES, "meshShader"));
    public static final List<VulkanFeature> FRAGMENT_STORES_FEATURE_LIST = List.of(new VulkanFeature(VulkanFeatureSets.VK10_FEATURES_STRUCT, "fragmentStoresAndAtomics"));
    public static final List<VulkanFeature> REPRESENTATIVE_FEATURE_LIST = List.of(new VulkanFeature(REPRESENTATIVE_FEATURES, "representativeFragmentTest"));
    //?} else {
    /*private static final VulkanPNextStruct MESH_FEATURES = new VulkanPNextStruct(EXTMeshShader.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MESH_SHADER_FEATURES_EXT, VkPhysicalDeviceMeshShaderFeaturesEXT.SIZEOF);
    private static final VulkanPNextStruct REPRESENTATIVE_FEATURES = new VulkanPNextStruct(NVRepresentativeFragmentTest.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_REPRESENTATIVE_FRAGMENT_TEST_FEATURES_NV, VkPhysicalDeviceRepresentativeFragmentTestFeaturesNV.SIZEOF);
    public static final List<VulkanFeature> MESH_FEATURE_LIST = List.of(new VulkanFeature(MESH_FEATURES, "taskShader", VkPhysicalDeviceMeshShaderFeaturesEXT.TASKSHADER),
        new VulkanFeature(MESH_FEATURES, "meshShader", VkPhysicalDeviceMeshShaderFeaturesEXT.MESHSHADER));
    public static final List<VulkanFeature> FRAGMENT_STORES_FEATURE_LIST = List.of(new VulkanFeature(VulkanBackend.VK10_FEATURES_STRUCT, "fragmentStoresAndAtomics", VkPhysicalDeviceFeatures.FRAGMENTSTORESANDATOMICS));
    public static final List<VulkanFeature> REPRESENTATIVE_FEATURE_LIST = List.of(new VulkanFeature(REPRESENTATIVE_FEATURES, "representativeFragmentTest", VkPhysicalDeviceRepresentativeFragmentTestFeaturesNV.REPRESENTATIVEFRAGMENTTEST));
    *///?}
    public static final String MESH_EXTENSION = EXTMeshShader.VK_EXT_MESH_SHADER_EXTENSION_NAME;
    public static final String REPRESENTATIVE_EXTENSION = NVRepresentativeFragmentTest.VK_NV_REPRESENTATIVE_FRAGMENT_TEST_EXTENSION_NAME;
    //? if >= 26.3 {
    private static final FeatureSet MESH = new FeatureSet("Polydium mesh shaders", Set.of(MESH_EXTENSION), Set.copyOf(MESH_FEATURE_LIST));
    private static final FeatureSet FRAGMENT_STORES = new FeatureSet("Polydium mesh box occlusion", Set.of(), Set.copyOf(FRAGMENT_STORES_FEATURE_LIST));
    private static final FeatureSet REPRESENTATIVE = new FeatureSet("Polydium representative fragment test", Set.of(REPRESENTATIVE_EXTENSION), Set.copyOf(REPRESENTATIVE_FEATURE_LIST));
    //?}

    private static final int OUTPUT_VERTICES = 64;
    private static final int OUTPUT_PRIMITIVES = 48;
    private static final int MESH_INVOCATIONS = 32;
    private static final int TASK_SECTION_PAYLOAD_BYTES = 56;
    private static final int MIN_TASK_SECTIONS = 16;
    private static final int MESH_GROUPS_PER_TASK = 8192;
    private static final int INTEL_VENDOR = 0x8086;
    private static final int AMD_VENDOR = 0x1002;
    private static final int NVIDIA_VENDOR = 0x10DE;

    static boolean supported;
    static boolean boxOcclusion;
    static boolean representativeTest;
    static long maxStorageRange;
    static int maxDrawIndirectCount;
    static int maxPerStageStorageBuffers;
    static long deviceLocalHeap;
    static boolean integrated;
    static int timestampBits;
    static float timestampPeriod;
    private static VkPhysicalDevice device;
    private static boolean memoryBudget;
    static int taskSections = 32;
    static int meshInvocations = 32;
    static long maxMeshGroupsX = MESH_GROUPS_PER_TASK;
    static long maxMeshGroupsY = 1L;
    static long maxMeshGroupsTotal = MESH_GROUPS_PER_TASK;
    static boolean localPrimitives;
    static boolean localVertices;
    static boolean coherentTaskReads;
    static String meshConfig = "";

    private VkMeshSupport() {
    }

    //? if >= 26.3 {
    public static Set<FeatureSet> optionalFeatureSets() {
        return requested() ? Set.of(MESH, FRAGMENT_STORES, REPRESENTATIVE) : Set.of();
    }

    public static void onCreateDevice(FeatureSet enabled, VulkanPhysicalDevice physicalDevice) {
        onCreateDevice(enabled.contains(MESH), enabled.contains(FRAGMENT_STORES), enabled.contains(REPRESENTATIVE), enabled.extensions(), physicalDevice);
    }
    //?}

    public static boolean requested() {
        return MeshTerrainMixinPlugin.APPLY && PolydiumToggles.meshTerrain;
    }

    public static boolean supported() {
        return supported;
    }

    public static void onCreateDevice(boolean meshEnabled, boolean fragmentStores, boolean representative, Collection<String> extensions, VulkanPhysicalDevice physicalDevice) {
        supported = false;
        Nvidium.LOCAL_READ = physicalDevice.hasDeviceExtension("VK_KHR_dynamic_rendering_local_read");
        device = physicalDevice.vkPhysicalDevice();
        memoryBudget = physicalDevice.hasDeviceExtension(EXTMemoryBudget.VK_EXT_MEMORY_BUDGET_EXTENSION_NAME);
        boxOcclusion = fragmentStores;
        representativeTest = representative;

        String reason = null;
        if (!meshEnabled && !requested()) {
            reason = Nvidium.RESTART_REASON;
        } else if (!meshEnabled) {
            reason = "device lacks VK_EXT_mesh_shader with taskShader and meshShader";
        } else if (!extensions.contains("VK_KHR_dynamic_rendering")) {
            reason = "VK_KHR_dynamic_rendering is not enabled";
        } else if (!extensions.contains("VK_KHR_push_descriptor")) {
            reason = "VK_KHR_push_descriptor is not enabled";
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceProperties2 properties = VkPhysicalDeviceProperties2.calloc(stack).sType$Default();
            VkPhysicalDeviceMeshShaderPropertiesEXT mesh = VkPhysicalDeviceMeshShaderPropertiesEXT.calloc(stack).sType$Default();
            if (reason == null) {
                properties.pNext(mesh);
            }
            VK11.vkGetPhysicalDeviceProperties2(physicalDevice.vkPhysicalDevice(), properties);
            coherentTaskReads = properties.properties().vendorID() == AMD_VENDOR;
            integrated = properties.properties().deviceType() == VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU;
            if (reason == null) {
                int vendor = properties.properties().vendorID();
                reason = Nvidium.gpuTierReason(vendor == NVIDIA_VENDOR, vendor == INTEL_VENDOR, integrated, properties.properties().deviceNameString());
            }
            maxStorageRange = Integer.toUnsignedLong(properties.properties().limits().maxStorageBufferRange());
            maxDrawIndirectCount = (int) Math.min(Integer.MAX_VALUE, Integer.toUnsignedLong(properties.properties().limits().maxDrawIndirectCount()));
            maxPerStageStorageBuffers = (int) Math.min(Integer.MAX_VALUE, Integer.toUnsignedLong(properties.properties().limits().maxPerStageDescriptorStorageBuffers()));

            if (reason == null && (mesh.maxMeshOutputVertices() < OUTPUT_VERTICES || mesh.maxMeshOutputPrimitives() < OUTPUT_PRIMITIVES
                || mesh.maxMeshWorkGroupInvocations() < MESH_INVOCATIONS || mesh.maxTaskPayloadSize() < MIN_TASK_SECTIONS * TASK_SECTION_PAYLOAD_BYTES
                || mesh.maxTaskWorkGroupInvocations() < MIN_TASK_SECTIONS
                || Integer.toUnsignedLong(mesh.maxMeshWorkGroupCount(0)) < MESH_GROUPS_PER_TASK
                || Integer.toUnsignedLong(mesh.maxMeshWorkGroupTotalCount()) < MESH_GROUPS_PER_TASK)) {
                reason = "mesh shader limits too low (vertices " + mesh.maxMeshOutputVertices() + ", primitives " + mesh.maxMeshOutputPrimitives()
                    + ", invocations " + mesh.maxMeshWorkGroupInvocations() + ", payload " + mesh.maxTaskPayloadSize() + ")";
            }
            if (reason == null)
                chooseSizes(mesh);

            timestampPeriod = properties.properties().limits().timestampPeriod();
            IntBuffer families = stack.mallocInt(1);
            VK10.vkGetPhysicalDeviceQueueFamilyProperties(device, families, null);
            VkQueueFamilyProperties.Buffer queues = VkQueueFamilyProperties.calloc(families.get(0), stack);
            VK10.vkGetPhysicalDeviceQueueFamilyProperties(device, families, queues);
            timestampBits = 0;
            for (VkQueueFamilyProperties queue : queues) {
                if ((queue.queueFlags() & VK10.VK_QUEUE_GRAPHICS_BIT) != 0)
                    timestampBits = Math.max(timestampBits, queue.timestampValidBits());
            }

            VkPhysicalDeviceMemoryProperties memory = VkPhysicalDeviceMemoryProperties.calloc(stack);
            VK10.vkGetPhysicalDeviceMemoryProperties(physicalDevice.vkPhysicalDevice(), memory);
            deviceLocalHeap = 0L;
            for (int i = 0; i < memory.memoryHeapCount(); i++) {
                VkMemoryHeap heap = memory.memoryHeaps(i);
                if ((heap.flags() & VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) != 0)
                    deviceLocalHeap = Math.max(deviceLocalHeap, heap.size());
            }
        }

        Nvidium.MESH_UNSUPPORTED_REASON = reason;
        supported = reason == null;
        if (supported) {
            Nvidium.LOGGER.info("VK_EXT_mesh_shader terrain available (box occlusion: {}, local read: {}, representative fragment test: {})",
                boxOcclusion, Nvidium.LOCAL_READ, representativeTest);
            if (!boxOcclusion)
                Nvidium.LOGGER.warn("fragmentStoresAndAtomics unsupported: mesh terrain uses SODIUM occlusion on Vulkan");
        } else {
            Nvidium.LOGGER.info("VK_EXT_mesh_shader terrain unavailable: {}", reason);
        }
    }

    public static long[] memoryBudgetMB() {
        if (!memoryBudget || device == null)
            return null;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceMemoryBudgetPropertiesEXT budget = VkPhysicalDeviceMemoryBudgetPropertiesEXT.calloc(stack).sType$Default();
            VkPhysicalDeviceMemoryProperties2 memory = VkPhysicalDeviceMemoryProperties2.calloc(stack).sType$Default().pNext(budget);
            VK11.vkGetPhysicalDeviceMemoryProperties2(device, memory);
            long used = 0L;
            long total = 0L;
            for (int i = 0; i < memory.memoryProperties().memoryHeapCount(); i++) {
                if ((memory.memoryProperties().memoryHeaps(i).flags() & VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) != 0) {
                    used += budget.heapUsage(i);
                    total += budget.heapBudget(i);
                }
            }
            return new long[]{used >> 20, total >> 20};
        }
    }

    private static void chooseSizes(VkPhysicalDeviceMeshShaderPropertiesEXT mesh) {
        int task = powerOfTwo("polydium.meshTaskSections", mesh.maxPreferredTaskWorkGroupInvocations(), MIN_TASK_SECTIONS, 64);
        while (task > MIN_TASK_SECTIONS && (task > mesh.maxTaskWorkGroupInvocations() || task * TASK_SECTION_PAYLOAD_BYTES > mesh.maxTaskPayloadSize()))
            task >>= 1;
        int invocations = powerOfTwo("polydium.meshInvocations", mesh.maxPreferredMeshWorkGroupInvocations(), MESH_INVOCATIONS, 128);
        while (invocations > MESH_INVOCATIONS && (invocations > mesh.maxMeshWorkGroupInvocations()
            || invocations * 2 > mesh.maxMeshOutputVertices() || invocations > mesh.maxMeshOutputPrimitives()))
            invocations >>= 1;
        taskSections = task;
        meshInvocations = invocations;
        maxMeshGroupsX = Integer.toUnsignedLong(mesh.maxMeshWorkGroupCount(0));
        maxMeshGroupsY = Integer.toUnsignedLong(mesh.maxMeshWorkGroupCount(1));
        maxMeshGroupsTotal = Integer.toUnsignedLong(mesh.maxMeshWorkGroupTotalCount());
        String local = System.getProperty("polydium.meshLocalPrimitives");
        localPrimitives = local != null ? Boolean.parseBoolean(local) : !mesh.prefersCompactPrimitiveOutput();
        String localVertex = System.getProperty("polydium.meshLocalVertices");
        localVertices = localVertex != null ? Boolean.parseBoolean(localVertex) : mesh.prefersLocalInvocationVertexOutput();
        meshConfig = "task " + task + " sections, mesh " + invocations + " invocations (" + invocations / (localVertices ? 4 : 2) + " quads), "
            + (localVertices ? "local" : "shared") + " vertices, " + (localPrimitives ? "local" : "compact") + " primitives; device prefers task " + mesh.maxPreferredTaskWorkGroupInvocations()
            + ", mesh " + mesh.maxPreferredMeshWorkGroupInvocations() + ", local vertex/primitive " + mesh.prefersLocalInvocationVertexOutput()
            + "/" + mesh.prefersLocalInvocationPrimitiveOutput() + ", compact vertex/primitive " + mesh.prefersCompactVertexOutput()
            + "/" + mesh.prefersCompactPrimitiveOutput();
    }

    private static int powerOfTwo(String property, int preferred, int min, int max) {
        return Math.clamp(Integer.highestOneBit(Math.max(Integer.getInteger(property, preferred), 1)), min, max);
    }
}
//?}
