package org.polyfrost.polydium.irisvk.irisextra;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import fr.madu59.irisextra.client.config.SettingsManager;
import fr.madu59.irisextra.client.culling.ShadowBackFaceCullingState;
import fr.madu59.irisextra.client.culling.TerrainPipelines;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import org.joml.Matrix4f;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.shadows.ShadowRenderer;

import java.io.IOException;

public final class ShadowFaceCulling {
    private static final float EPSILON = 0.0001f;

    private static volatile ShadowBackFaceCullingState pipelineMode = SettingsManager.SHADOW_BACK_FACE_CULLING.getValue();

    private ShadowFaceCulling() {
    }

    public static boolean cullsPipeline(RenderPipeline pipeline) {
        return culls(pipelineMode, pipeline);
    }

    public static boolean cullsFaces(RenderPipeline pipeline) {
        return culls(SettingsManager.SHADOW_BACK_FACE_CULLING.getValue(), pipeline);
    }

    private static boolean culls(ShadowBackFaceCullingState mode, RenderPipeline pipeline) {
        return switch (mode) {
            case DISABLED -> false;
            case CUTOUT_TERRAIN_ONLY -> TerrainPipelines.isCutout(pipeline);
            case TERRAIN -> TerrainPipelines.isSolidOrCutout(pipeline);
        };
    }

    public static int visibleFaces() {
        Matrix4f modelView = ShadowRenderer.MODELVIEW;
        return 1 << ModelQuadFacing.UNASSIGNED.ordinal()
                | facesTowards(modelView.m02(), ModelQuadFacing.POS_X, ModelQuadFacing.NEG_X)
                | facesTowards(modelView.m12(), ModelQuadFacing.POS_Y, ModelQuadFacing.NEG_Y)
                | facesTowards(modelView.m22(), ModelQuadFacing.POS_Z, ModelQuadFacing.NEG_Z);
    }

    private static int facesTowards(float light, ModelQuadFacing positive, ModelQuadFacing negative) {
        return (light > -EPSILON ? 1 << positive.ordinal() : 0) | (light < EPSILON ? 1 << negative.ordinal() : 0);
    }

    public static int batchKey() {
        return SettingsManager.SHADOW_BACK_FACE_CULLING.getValue().ordinal() << ModelQuadFacing.COUNT | visibleFaces();
    }

    public static void settingsSaved() {
        ShadowBackFaceCullingState mode = SettingsManager.SHADOW_BACK_FACE_CULLING.getValue();
        if (mode == pipelineMode) return;
        pipelineMode = mode;
        if (!Iris.isPackInUseQuick()) return;
        try {
            Iris.reload();
        } catch (IOException e) {
            Iris.logger.error("Failed to reload shaders after changing shadow face culling", e);
        }
    }
}
