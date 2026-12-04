package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.10 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 1.21.5 {
import net.minecraft.client.renderer.entity.state.SheepRenderState;
//?} else if >= 1.21.4 {
/^import net.minecraft.client.renderer.entity.layers.SheepWoolLayer;
^///?} else {
/^import net.minecraft.client.renderer.entity.layers.SheepFurLayer;
^///?}
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 1.21.5 {
@Mixin(SheepRenderState.class)
//?} else if >= 1.21.4 {
/^@Mixin(SheepWoolLayer.class)
^///?} else {
/^@Mixin(SheepFurLayer.class)
^///?}
public abstract class MixinEasterEggNameSheep {
    //? if >= 1.21.5 {
    @WrapOperation(method = "isJebSheep", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    //?} else if >= 1.21.4 {
    /^@WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/renderer/entity/state/SheepRenderState;FF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    ^///?} else {
    /^@WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Sheep;FFFFFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    ^///?}
    private String polydium$boundedName(Component name, Operation<String> original) {
        return PolydiumToggles.cheapNameBiomeChecks ? name.getString("jeb_".length() + 1) : original.call(name);
    }
}
*///?}
