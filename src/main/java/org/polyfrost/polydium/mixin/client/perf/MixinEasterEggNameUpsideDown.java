package org.polyfrost.polydium.mixin.client.perf;

//? if < 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.10 {
import org.polyfrost.lint.annotations.AllowInjector;
//?} else {
/^import org.polyfrost.polydium.client.perf.EasterEggNames;
^///?}

@Mixin(LivingEntityRenderer.class)
public abstract class MixinEasterEggNameUpsideDown {
    //? if >= 1.21.10 {
    @AllowInjector.OriginalCall(reason = "Reads only as much of the same name as the check compares, like 26.4")
    @WrapOperation(method = "isEntityUpsideDown", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private String polydium$boundedName(Component name, Operation<String> original) {
        return name.getString("Dinnerbone".length() + 1);
    }
    //?} else {
    /^@WrapOperation(method = "isEntityUpsideDown", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private static String polydium$inline$boundedName(Component name, Operation<String> original) {
        String start = EasterEggNames.bounded(name, "Dinnerbone".length());
        return start != null ? start : original.call(name);
    }
    ^///?}
}
*///?}
