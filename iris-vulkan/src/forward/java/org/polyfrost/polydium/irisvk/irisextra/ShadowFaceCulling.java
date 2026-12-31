package org.polyfrost.polydium.irisvk.irisextra;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import fr.madu59.irisextra.client.config.SettingsManager;
import fr.madu59.irisextra.client.culling.ShadowBackFaceCullingState;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import org.joml.Matrix4f;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.shadows.ShadowRenderer;

import java.io.IOException;
import java.util.Set;

public final class ShadowFaceCulling {
    private static final float EPSILON = 0.0001f;

    // Iris Extra 0.0.1 has no TerrainPipelines class to ask
    private static final Set<String> SOLID = Set.of("pipeline/terrain_solid", "pipeline/terrain_solid_mipped",
            "pipeline/solid_terrain", "pipeline/solid_mipped_terrain");
    private static final Set<String> CUTOUT = Set.of("pipeline/terrain_cutout", "pipeline/terrain_cutout_mipped",
            "pipeline/cutout_terrain", "pipeline/cutout_mipped_terrain");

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
        String path = pipeline.getLocation().getPath();
        return switch (mode) {
            case DISABLED -> false;
            case CUTOUT_TERRAIN_ONLY -> CUTOUT.contains(path);
            case TERRAIN -> CUTOUT.contains(path) || SOLID.contains(path);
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
