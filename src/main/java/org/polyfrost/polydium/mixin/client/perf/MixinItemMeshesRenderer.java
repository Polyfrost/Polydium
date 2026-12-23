package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
//? if >= 26.3
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.polyfrost.polydium.client.perf.ItemMeshFrame;
import org.polyfrost.polydium.client.perf.ItemMeshes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTypeFeatureRenderer.class)
public abstract class MixinItemMeshesRenderer implements ItemMeshes.Renderer {
    @Shadow
    private RenderTypeFeatureRenderer.Group currentGroup;

    @Unique
    private ItemMeshFrame polydium$meshedItems;

    @Shadow
    protected abstract VertexConsumer getVertexBuilder(RenderType renderType);

    @Override
    public ItemMeshFrame polydium$itemFrame() {
        if (this.polydium$meshedItems == null) {
            this.polydium$meshedItems = ItemMeshes.newFrame();
        }
        return this.polydium$meshedItems;
    }

    @Override
    public ItemMeshFrame.Draw polydium$drawOf(RenderType type) {
        this.getVertexBuilder(type);
        ModelInstancingGroupAccessor group = (ModelInstancingGroupAccessor) (Object) this.currentGroup;
        return group.polydium$lastRenderType() == type ? (ItemMeshFrame.Draw) group.polydium$lastDraw() : null;
    }

    @WrapOperation(method = "executeGroup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;getExecuteInfo(Lnet/minecraft/client/renderer/StagedVertexBuffer$Draw;)Lnet/minecraft/client/renderer/StagedVertexBuffer$ExecuteInfo;"))
    //? if >= 26.3 {
    private StagedVertexBuffer.ExecuteInfo polydium$drawItemMeshes(StagedVertexBuffer buffer, StagedVertexBuffer.Draw draw, Operation<StagedVertexBuffer.ExecuteInfo> original, @Local PreparedRenderType type, @Local(argsOnly = true) RenderPass renderPass) {
    //?} else {
    /*private StagedVertexBuffer.ExecuteInfo polydium$drawItemMeshes(StagedVertexBuffer buffer, StagedVertexBuffer.Draw draw, Operation<StagedVertexBuffer.ExecuteInfo> original, @Local PreparedRenderType type) {
    *///?}
        ItemMeshFrame.Batch batch = ((ItemMeshFrame.Draw) draw).polydium$itemBatch();
        if (batch != null) {
            ItemMeshes.draw(batch, type/*? if >= 26.3 {*/, renderPass/*?}*/);
        }
        return original.call(buffer, draw);
    }

    @Inject(method = "finishExecute", at = @At("HEAD"))
    private void polydium$clearItemMeshes(CallbackInfo ci) {
        if (this.polydium$meshedItems != null) {
            this.polydium$meshedItems.clear();
        }
    }
}
//?}
