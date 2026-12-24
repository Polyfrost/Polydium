package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 26.2 {
/*import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
//?} else {
/^import net.minecraft.client.renderer.entity.EntityRenderer;
^///?}
import net.minecraft.network.chat.Component;
//? if >= 26.1 {
import org.joml.Matrix4fc;
//?} else {
/^import org.joml.Matrix4f;
^///?}
import org.polyfrost.polydium.compat.NametagBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//? if >= 1.21.11 {
@Mixin(NameTagFeatureRenderer.class)
//?} else {
/^@Mixin(EntityRenderer.class)
^///?}
public abstract class MixinNametagText {
    //? if >= 26.1 {
    @ModifyArg(method = "renderTranslucent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"), index = 6)
    private MultiBufferSource polydium$nametagTypes(Component text, float x, float y, int color, boolean shadow, Matrix4fc pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light) {
    //?} else if >= 1.21.11 {
    /^@ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"), index = 6)
    private MultiBufferSource polydium$nametagTypes(Component text, float x, float y, int color, boolean shadow, Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light) {
    ^///?} else {
    /^@ModifyArg(method = "renderNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"), index = 6)
    private MultiBufferSource polydium$nametagTypes(Component text, float x, float y, int color, boolean shadow, Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light) {
    ^///?}
        //? if >= 1.21.11 {
        return background != 0 ? NametagBuffers.wrap(buffers) : buffers;
        //?} else {
        /^// A sneaking name's background is in front of its text here and writes depth, so it has to stay last
        return background != 0 && mode == Font.DisplayMode.SEE_THROUGH ? NametagBuffers.wrap(buffers) : buffers;
        ^///?}
    }
}
*///?}
