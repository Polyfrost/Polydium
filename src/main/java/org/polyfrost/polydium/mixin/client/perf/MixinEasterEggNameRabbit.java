package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.10 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.EasterEggNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RabbitRenderer.class)
public abstract class MixinEasterEggNameRabbit {
    //? if >= 1.21.4 {
    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/entity/animal/Rabbit;Lnet/minecraft/client/renderer/entity/state/RabbitRenderState;F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    //?} else {
    /^@WrapOperation(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Rabbit;)Lnet/minecraft/resources/ResourceLocation;", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    ^///?}
    private String polydium$matchedName(Component name, Operation<String> original) {
        if (!PolydiumToggles.cheapNameBiomeChecks) {
            return original.call(name);
        }
        return EasterEggNames.strippedEquals(name, "Toast") ? "Toast" : "";
    }

    //? if >= 1.21.4 {
    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/entity/animal/Rabbit;Lnet/minecraft/client/renderer/entity/state/RabbitRenderState;F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/ChatFormatting;stripFormatting(Ljava/lang/String;)Ljava/lang/String;"))
    //?} else {
    /^@WrapOperation(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Rabbit;)Lnet/minecraft/resources/ResourceLocation;", at = @At(value = "INVOKE", target = "Lnet/minecraft/ChatFormatting;stripFormatting(Ljava/lang/String;)Ljava/lang/String;"))
    ^///?}
    private String polydium$skipStrip(String name, Operation<String> original) {
        return PolydiumToggles.cheapNameBiomeChecks ? name : original.call(name);
    }
}
*///?}
