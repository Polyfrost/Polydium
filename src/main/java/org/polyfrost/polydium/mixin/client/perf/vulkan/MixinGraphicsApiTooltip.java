package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.VulkanAvailability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Options.class)
public abstract class MixinGraphicsApiTooltip {
    @ModifyExpressionValue(method = "lambda$new$8", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;GRAPHICS_API_TOOLTIP:Lnet/minecraft/network/chat/Component;"))
    private Component polydium$explainUnavailable(Component tooltip, @Local(argsOnly = true) PreferredGraphicsApi value) {
        Component unavailable = VulkanAvailability.unavailableLine();
        if (value == PreferredGraphicsApi.OPENGL || unavailable == null)
            return tooltip;
        return CommonComponents.joinLines(tooltip, CommonComponents.EMPTY, unavailable);
    }
}
//?} else if >= 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.VulkanAvailability;
import org.polyfrost.polydium.client.VulkanPrompt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public abstract class MixinGraphicsApiTooltip {
    // Graphics API option tooltip: says why when Vulkan can't start here
    @ModifyExpressionValue(method = "lambda$new$8", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;GRAPHICS_API_TOOLTIP_VULKAN:Lnet/minecraft/network/chat/Component;"))
    private Component polydium$explainUnavailable(Component tooltip) {
        return VulkanAvailability.vulkanTooltip();
    }

    @Inject(method = "save", at = @At("TAIL"))
    private void polydium$recordGraphicsApi(CallbackInfo ci) {
        VulkanPrompt.saved(((Options) (Object) this).preferredGraphicsBackend().get().toString());
    }
}
*///?}
