package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
//? if >= 26.3 {
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.oit.OitStage;
//?}
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.InstancedFrame;
import org.polyfrost.polydium.client.perf.InstancedDraw;
import org.polyfrost.polydium.client.perf.ModelInstancingRenderer;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTypeFeatureRenderer.class)
public abstract class MixinModelInstancingRenderer implements ModelInstancingRenderer {
    @Shadow
    private RenderTypeFeatureRenderer.Group currentGroup;

    @Unique
    private @Nullable InstancedFrame polydium$instanced;

    @Override
    public InstancedFrame polydium$instancedFrame() {
        if (this.polydium$instanced == null) {
            this.polydium$instanced = ModelInstancing.newFrame();
        }
        return this.polydium$instanced;
    }

    @Override
    public @Nullable InstancedDraw polydium$currentDraw() {
        return this.currentGroup.lastDraw;
    }

    @Override
    public @Nullable RenderType polydium$currentType() {
        return this.currentGroup.lastRenderType;
    }

    @WrapOperation(method = "executeGroup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;getExecuteInfo(Lnet/minecraft/client/renderer/StagedVertexBuffer$Draw;)Lnet/minecraft/client/renderer/StagedVertexBuffer$ExecuteInfo;"))
    //? if >= 26.3 {
    private StagedVertexBuffer.ExecuteInfo polydium$drawInstanced(StagedVertexBuffer buffer, StagedVertexBuffer.Draw draw, Operation<StagedVertexBuffer.ExecuteInfo> original, FeatureFrameContext context, OitStage stage, RenderPass renderPass, @Local PreparedRenderType type) {
    //?} else {
    /*private StagedVertexBuffer.ExecuteInfo polydium$drawInstanced(StagedVertexBuffer buffer, StagedVertexBuffer.Draw draw, Operation<StagedVertexBuffer.ExecuteInfo> original, @Local PreparedRenderType type) {
    *///?}
        InstancedFrame.Batch batch = draw.polydium$instanced();
        InstancedFrame instanced = this.polydium$instanced;
        if (batch != null && instanced != null) {
            ModelInstancing.draw(instanced, batch, type/*? if >= 26.3 {*/, renderPass/*?}*/);
        }
        return original.call(buffer, draw);
    }

    @Inject(method = "finishExecute", at = @At("HEAD"))
    private void polydium$clearInstanced(CallbackInfo ci) {
        if (this.polydium$instanced != null) {
            this.polydium$instanced.clear();
        }
    }
}
//?}
