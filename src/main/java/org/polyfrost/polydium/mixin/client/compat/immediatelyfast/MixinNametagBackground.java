package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.polyfrost.polydium.compat.NametagBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
public abstract class MixinNametagBackground {
    @WrapOperation(method = "finish", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer polydium$backgroundBuffer(MultiBufferSource buffers, RenderType type, Operation<VertexConsumer> original) {
        return buffers instanceof NametagBuffers nametag ? nametag.getBackgroundBuffer(type) : original.call(buffers, type);
    }
}
*///?}
