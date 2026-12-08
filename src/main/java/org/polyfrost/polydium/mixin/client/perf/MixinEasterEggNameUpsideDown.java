package org.polyfrost.polydium.mixin.client.perf;

//? if < 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if < 1.21.10
/*import net.minecraft.ChatFormatting;*/
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.PolydiumToggles;
//? if < 1.21.10
/*import org.polyfrost.polydium.client.perf.EasterEggNames;*/
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinEasterEggNameUpsideDown {
    //? if >= 1.21.10 {
    @WrapOperation(method = "isEntityUpsideDown", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private String polydium$boundedName(Component name, Operation<String> original) {
        return PolydiumToggles.cheapNameBiomeChecks ? name.getString("Dinnerbone".length() + 1) : original.call(name);
    }
    //?} else {
    /*@WrapOperation(method = "isEntityUpsideDown", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private static String polydium$matchedName(Component name, Operation<String> original) {
        if (!PolydiumToggles.cheapNameBiomeChecks) {
            return original.call(name);
        }
        if (EasterEggNames.strippedEquals(name, "Dinnerbone")) {
            return "Dinnerbone";
        }
        return EasterEggNames.strippedEquals(name, "Grumm") ? "Grumm" : "";
    }

    @WrapOperation(method = "isEntityUpsideDown", at = @At(value = "INVOKE", target = "Lnet/minecraft/ChatFormatting;stripFormatting(Ljava/lang/String;)Ljava/lang/String;"))
    private static String polydium$skipStrip(String name, Operation<String> original) {
        return PolydiumToggles.cheapNameBiomeChecks ? name : original.call(name);
    }
    *///?}
}
//?}
