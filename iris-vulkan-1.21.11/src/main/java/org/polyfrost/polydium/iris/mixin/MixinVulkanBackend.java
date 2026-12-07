package org.polyfrost.polydium.iris.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.polyfrost.polydium.vulkan.VulkanBackend;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanPhysicalDevice;
import org.polyfrost.polydium.vulkan.init.VulkanFeature;
import com.mojang.logging.LogUtils;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.vulkan.VulkanPipelineLibraries;
import org.polyfrost.polydium.iris.vulkan.VulkanShaderFeatures;
import org.polyfrost.polydium.iris.vulkan.compat.FeatureSet;
import org.polyfrost.polydium.iris.vulkan.compat.VulkanEnabledFeatures;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Mixin(VulkanBackend.class)
public class MixinVulkanBackend {
	@Unique
	private static final Logger IRIS_LOGGER = LogUtils.getLogger();

	@ModifyExpressionValue(method = "createDeviceChecked(JLcom/mojang/blaze3d/shaders/ShaderSource;Lorg/polyfrost/polydium/vulkan/compat/GpuDebugOptions;)Lcom/mojang/blaze3d/systems/GpuDevice;", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/compat/GpuDebugOptions;useLabels()Z"))
	private boolean iris$enableDebugLabels(boolean enabled) {
		return enabled || Iris.getIrisConfig().areDebugOptionsEnabled();
	}

	// Polydium has no feature-set registry, so Iris's required sets join the device suitability check here.
	@ModifyReturnValue(method = "isDeviceSuitable", at = @At("RETURN"))
	private static boolean iris$requireRenderingFeatures(boolean suitable, @Local(argsOnly = true) VkPhysicalDevice device) {
		if (!suitable) {
			return false;
		}
		Set<VulkanFeature> missing = VulkanShaderFeatures.REQUIRED.unsupportedFeatures(device);
		if (!missing.isEmpty()) {
			IRIS_LOGGER.warn("Device does not have features Iris requires: {}", missing.stream().map(VulkanFeature::name).toList());
			return false;
		}
		return true;
	}

	@WrapOperation(method = "createDeviceChecked(JLcom/mojang/blaze3d/shaders/ShaderSource;Lorg/polyfrost/polydium/vulkan/compat/GpuDebugOptions;)Lcom/mojang/blaze3d/systems/GpuDevice;", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanBackend;createDevice(Ljava/util/Collection;Lorg/polyfrost/polydium/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;"))
	private static VkDevice iris$enableShaderFeatures(Collection<String> extensions, VulkanPhysicalDevice physicalDevice, Set<VulkanFeature> features,
		Operation<VkDevice> original, @Share("irisEnabledFeatures") LocalRef<FeatureSet> enabled) {
		VkPhysicalDevice device = physicalDevice.vkPhysicalDevice();
		Set<String> deviceExtensions = FeatureSet.enumerateExtensions(device);

		features.addAll(VulkanShaderFeatures.REQUIRED.features());

		// MoltenVK lacks triangleFans, so each portability feature is enabled on its own instead of as one set.
		if (deviceExtensions.containsAll(VulkanShaderFeatures.PORTABILITY_SUBSET.extensions())) {
			extensions.addAll(VulkanShaderFeatures.PORTABILITY_SUBSET.extensions());
			features.addAll(VulkanShaderFeatures.PORTABILITY_SUBSET.supportedFeatures(device));
		}

		for (FeatureSet optional : List.of(VulkanPipelineLibraries.FEATURES, VulkanShaderFeatures.GEOMETRY, VulkanShaderFeatures.TESSELLATION)) {
			if (optional.isSupported(device, deviceExtensions)) {
				extensions.addAll(optional.extensions());
				features.addAll(optional.features());
				IRIS_LOGGER.info("Enabling optional FeatureSet [{}]", optional.name());
			} else {
				IRIS_LOGGER.info("Optional FeatureSet [{}] not supported", optional.name());
			}
		}

		FeatureSet shaderFeatures = VulkanShaderFeatures.getOptionalFeatures(device);
		extensions.addAll(shaderFeatures.extensions());
		features.addAll(shaderFeatures.features());

		enabled.set(new FeatureSet("Enabled", Set.copyOf(extensions), features));
		return original.call(extensions, physicalDevice, features);
	}

	@ModifyExpressionValue(method = "createDeviceChecked(JLcom/mojang/blaze3d/shaders/ShaderSource;Lorg/polyfrost/polydium/vulkan/compat/GpuDebugOptions;)Lcom/mojang/blaze3d/systems/GpuDevice;", at = @At(value = "NEW", target = "Lorg/polyfrost/polydium/vulkan/VulkanDevice;"))
	private static VulkanDevice iris$recordEnabledFeatures(VulkanDevice device, @Share("irisEnabledFeatures") LocalRef<FeatureSet> enabled) {
		((VulkanEnabledFeatures) device).iris$setEnabledFeatures(enabled.get());
		return device;
	}
}
