package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 26.2 {
/*//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.polyfrost.polydium.compat.NametagBackground;
//?} else {
/^import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.polyfrost.polydium.compat.NametagBuffers;
^///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 1.21.11 {
@Mixin(targets = "net.minecraft.client.gui.Font$GlyphVisitor$1")
//?} else {
/^@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
^///?}
public abstract class MixinNametagBackground {
    //? if >= 1.21.11 {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/TextRenderable;renderType(Lnet/minecraft/client/gui/Font$DisplayMode;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType polydium$backgroundType(RenderType type) {
        return NametagBackground.nametagType(type);
    }
    //?} else {
    /^@WrapOperation(method = "finish", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer polydium$backgroundBuffer(MultiBufferSource buffers, RenderType type, Operation<VertexConsumer> original) {
        return buffers instanceof NametagBuffers nametag ? nametag.getBackgroundBuffer(type) : original.call(buffers, type);
    }
    ^///?}
}
*///?}
