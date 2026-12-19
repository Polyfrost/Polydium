package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.RenderType;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitStage;
import java.util.function.Function;
//?}
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.item.ItemDisplayContext;

@Mixin(SubmitNodeCollection.class)
public class MixinOitlessRenderTypeFallback {
    @Shadow
    @Final
    public SimpleFeatureRenderPhase solid;

    @Shadow
    @Final
    public SimpleFeatureRenderPhase oitTranslucent;

    @ModifyExpressionValue(method = "submitCustomGeometry", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;translucentCustomGeometry:Lnet/minecraft/client/renderer/feature/phase/SimpleFeatureRenderPhase;"))
    private SimpleFeatureRenderPhase polydium$customGeometryWithoutOit(SimpleFeatureRenderPhase phase, PoseStack poseStack, RenderType renderType) {
        return this.polydium$needsFallback(phase, renderType) ? this.solid : phase;
    }

    @ModifyExpressionValue(method = "submitModel", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;translucentModels:Lnet/minecraft/client/renderer/feature/phase/FeatureRenderPhase;"))
    private FeatureRenderPhase<?> polydium$modelWithoutOit(FeatureRenderPhase<?> phase, Model<?> model, Object state, PoseStack poseStack, RenderType renderType) {
        return this.polydium$needsFallback(phase, renderType) ? this.solid : phase;
    }

    @ModifyExpressionValue(method = "submitBlockModel", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;translucentBlocksAndItems:Lnet/minecraft/client/renderer/feature/phase/FeatureRenderPhase;"))
    private FeatureRenderPhase<?> polydium$blockModelWithoutOit(FeatureRenderPhase<?> phase, PoseStack poseStack, RenderType renderType) {
        return this.polydium$needsFallback(phase, renderType) ? this.solid : phase;
    }

    @ModifyExpressionValue(method = "submitShapeOutline", at = {
            @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;shapeOutlines:Lnet/minecraft/client/renderer/feature/phase/SimpleFeatureRenderPhase;"),
            @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;afterTerrain:Lnet/minecraft/client/renderer/feature/phase/SimpleFeatureRenderPhase;")
    })
    private SimpleFeatureRenderPhase polydium$shapeOutlineWithoutOit(SimpleFeatureRenderPhase phase, PoseStack poseStack, VoxelShape shape, RenderType renderType) {
        return this.polydium$needsFallback(phase, renderType) ? this.solid : phase;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @ModifyExpressionValue(method = "submitItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;translucentBlocksAndItems:Lnet/minecraft/client/renderer/feature/phase/FeatureRenderPhase;"))
    private FeatureRenderPhase<?> polydium$itemWithoutOit(FeatureRenderPhase<?> phase, PoseStack poseStack, ItemDisplayContext displayContext, int light, int overlay, int outlineColor, int[] tintLayers, ItemQuads quads, FoilType foilType) {
        if (phase != this.oitTranslucent)
            return phase;

        for (BakedQuad quad : quads.translucent()) {
            BakedQuad.MaterialInfo info = quad.materialInfo();
            RenderType renderType = switch (foilType) {
                case NONE -> info.itemRenderType();
                case STANDARD -> info.itemGlintRenderType();
                case SPECIAL -> info.itemGlintSpecialRenderType();
            };
            if (polydium$lacksOitPipeline(renderType))
                return this.solid;
        }

        return phase;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Unique
    private boolean polydium$needsFallback(FeatureRenderPhase<?> phase, RenderType renderType) {
        return phase == this.oitTranslucent && polydium$lacksOitPipeline(renderType);
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Unique
    private static boolean polydium$lacksOitPipeline(RenderType renderType) {
        //? if >= 26.4 {
        // Modded providers often ignore the stage and return their plain pipeline, which cannot run in an OIT subpass.
        Function<OitStage, RenderPipeline> provider = ((RenderSetupOitAccessor) (Object) ((RenderTypeSetupAccessor) renderType).polydium$state()).polydium$pipelineProvider();
        RenderPipeline oit = provider.apply(OitStage.ACCUMULATE);
        return oit == null || oit == provider.apply(null);
        //?} else {
        /*return ((RenderSetupOitAccessor) (Object) ((RenderTypeSetupAccessor) renderType).polydium$state()).polydium$oitPipelineSet() == null;
        *///?}
    }
}
//?}
