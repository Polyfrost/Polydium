package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 && < 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MobRenderer.class)
public abstract class MixinEasterEggNameMagic {
    @WrapOperation(method = "checkMagicName", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private static String polydium$boundedName(Component name, Operation<String> original, @Local(argsOnly = true) String magicName) {
        return PolydiumToggles.cheapNameBiomeChecks ? name.getString(magicName.length() + 1) : original.call(name);
    }
}
//?}
