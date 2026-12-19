package org.polyfrost.polydium.mixin.client.compat.cwb;

//? if >= 1.21.11 && sodium {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.api.config.option.OptionImpact;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.polyfrost.polydium.client.PolydiumConfig;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.compat.CwbBorderlessPresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gui.SodiumConfigBuilder", remap = false)
public abstract class MixinCwbSodiumBorderlessOption {
    @WrapOperation(
            method = "buildGeneralPage",
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=sodium:general.fullscreen_resolution")),
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/api/config/structure/OptionGroupBuilder;addOption(Lnet/caffeinemc/mods/sodium/api/config/structure/OptionBuilder;)Lnet/caffeinemc/mods/sodium/api/config/structure/OptionGroupBuilder;", ordinal = 0),
            require = 0
    )
    private OptionGroupBuilder polydium$addCaptureFriendlyBorderless(OptionGroupBuilder group, OptionBuilder option, Operation<OptionGroupBuilder> original, @Local(argsOnly = true) ConfigBuilder builder) {
        OptionGroupBuilder result = original.call(group, option);
        if (Util.getPlatform() != Util.OS.WINDOWS)
            return result;
        return result.addOption(builder.createBooleanOption(Identifier.fromNamespaceAndPath("polydium", "general.capture_friendly_borderless"))
                .setStorageHandler(PolydiumConfig.INSTANCE::save)
                .setName(Component.translatable("polydium.options.captureFriendlyBorderless"))
                .setTooltip(Component.translatable("polydium.options.captureFriendlyBorderless.tooltip"))
                .setImpact(OptionImpact.VARIES)
                .setDefaultValue(false)
                .setEnabled(CwbBorderlessPresent.deviceSupported)
                .setBinding(value -> PolydiumToggles.captureFriendlyBorderless = value, () -> PolydiumToggles.captureFriendlyBorderless)
                .setApplyHook(state -> CwbBorderlessPresent.invalidateSurface()));
    }
}
//?}
