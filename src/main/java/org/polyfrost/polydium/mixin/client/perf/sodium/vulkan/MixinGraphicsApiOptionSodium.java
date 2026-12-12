package org.polyfrost.polydium.mixin.client.perf.sodium.vulkan;

import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.EnumOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionPageBuilder;
import net.caffeinemc.mods.sodium.client.gui.SodiumConfigBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.VulkanAvailability;
import org.polyfrost.polydium.vulkan.GraphicsApi;
import org.polyfrost.polydium.vulkan.IrisVulkan;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SodiumConfigBuilder.class, remap = false)
public class MixinGraphicsApiOptionSodium {

    @Shadow
    @Final
    private StorageEventHandler vanillaStorage;

    // Sodium 0.9.4 added a VanillaOptions parameter; @Local keeps one handler for both signatures
    @Inject(method = "buildGeneralPage", at = @At("RETURN"))
    private void polydium$graphicsApi(CallbackInfoReturnable<OptionPageBuilder> cir, @Local(argsOnly = true) ConfigBuilder builder) {
        cir.getReturnValue().addOptionGroup(builder.createOptionGroup().addOption(
                builder.createEnumOption(Identifier.fromNamespaceAndPath("sodium", "general.graphics_api"), GraphicsApi.class)
                        .setStorageHandler(this.vanillaStorage)
                        .setName(Component.translatable("options.graphicsApi"))
                        .setTooltip(api -> api == GraphicsApi.VULKAN ? VulkanAvailability.vulkanTooltip() : Component.translatable("options.graphicsApi.tooltip"))
                        .setElementNameProvider(EnumOptionBuilder.nameProviderFrom(
                                Component.translatable("options.graphicsApi.default"),
                                Component.translatable("options.graphicsApi.opengl"),
                                Component.translatable("options.graphicsApi.vulkanSodium")))
                        .setDefaultValue(GraphicsApi.DEFAULT)
                        .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
                        .setBinding(IrisVulkan::selectGraphicsApi, GraphicsApi.OPTION::get)));
    }
}
