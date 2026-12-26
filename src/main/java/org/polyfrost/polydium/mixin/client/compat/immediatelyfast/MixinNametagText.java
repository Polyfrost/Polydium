package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 26.2 {
/*//? if >= 1.21.11 {
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.polyfrost.polydium.compat.NametagBackground;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else {
/^import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.polyfrost.polydium.compat.NametagBuffers;
^///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//? if >= 1.21.11 {
@Mixin(NameTagFeatureRenderer.class)
//?} else {
/^@Mixin(EntityRenderer.class)
^///?}
public abstract class MixinNametagText {
    //? if >= 1.21.11 {
    //? if >= 26.1 {
    @ModifyArg(method = "renderTranslucent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"), index = 8)
    //?} else {
    /^@ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"), index = 8)
    ^///?}
    private int polydium$markBackground(int background) {
        NametagBackground.begin(background != 0);
        return background;
    }

    @Inject(method = {"render", "renderTranslucent"}, at = @At("RETURN"))
    private void polydium$nametagsDone(CallbackInfo ci) {
        NametagBackground.begin(false);
    }
    //?} else {
    /^@ModifyArg(method = "renderNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"), index = 6)
    private MultiBufferSource polydium$nametagTypes(MultiBufferSource buffers) {
        return NametagBuffers.wrap(buffers);
    }
    ^///?}
}
*///?}
