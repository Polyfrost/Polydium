package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.OutlineScissor;
import org.polyfrost.polydium.client.perf.OutlineScissorDraw;
import org.polyfrost.polydium.client.perf.OutlineScissorDrawGroup;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;

@Mixin(targets = "net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer$Group")
public abstract class MixinOutlineScissorGroup implements OutlineScissorDrawGroup {
    @Shadow
    @Final
    private List<StagedVertexBuffer.Draw> draws;

    @Shadow
    @Final
    private List<PreparedRenderType> drawRenderTypes;

    @Override
    public List<StagedVertexBuffer.Draw> polydium$draws() {
        return this.draws;
    }

    @Override
    public List<PreparedRenderType> polydium$drawRenderTypes() {
        return this.drawRenderTypes;
    }

    @ModifyArg(method = "getOrAddDraw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;appendDraw(Lcom/mojang/blaze3d/vertex/VertexFormat;Lcom/mojang/renderpearl/api/pipeline/PrimitiveTopology;Lcom/mojang/blaze3d/vertex/VertexSorting;)Lnet/minecraft/client/renderer/StagedVertexBuffer$Draw;"), index = 2)
    private @Nullable VertexSorting polydium$sortQuadsOnly(VertexFormat format, PrimitiveTopology topology, @Nullable VertexSorting sorting) {
        return topology == PrimitiveTopology.QUADS ? sorting : null;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @ModifyExpressionValue(method = "getOrAddDraw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;appendDraw(Lcom/mojang/blaze3d/vertex/VertexFormat;Lcom/mojang/renderpearl/api/pipeline/PrimitiveTopology;Lcom/mojang/blaze3d/vertex/VertexSorting;)Lnet/minecraft/client/renderer/StagedVertexBuffer$Draw;"))
    private StagedVertexBuffer.Draw polydium$trackOutlineDraw(StagedVertexBuffer.Draw draw, RenderType renderType) {
        if (OutlineScissor.active() && renderType.isOutline() && renderType.format() == DefaultVertexFormat.POSITION_TEX_COLOR)
            ((OutlineScissorDraw) draw).polydium$trackOutline();
        return draw;
    }
}
//?}
