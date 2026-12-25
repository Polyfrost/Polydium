package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.10 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.perf.EasterEggNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RabbitRenderer.class)
public abstract class MixinEasterEggNameRabbit {
    @WrapOperation(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Rabbit;)Lnet/minecraft/resources/ResourceLocation;", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private String polydium$inline$boundedName(Component name, Operation<String> original) {
        String start = EasterEggNames.bounded(name, "Toast".length());
        return start != null ? start : original.call(name);
    }
}
*///?}
