package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.client.perf.EasterEggNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MobRenderer.class)
public abstract class MixinEasterEggNameMagic {
    @AllowInjector.OriginalCall(reason = "Reads only as much of the same name as the check compares, like 26.4")
    @WrapOperation(method = "checkMagicName", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private static String polydium$boundedName(Component name, Operation<String> original, Entity entity, String magicName) {
        return EasterEggNames.start(name, magicName.length());
    }
}
*///?}
