package org.polyfrost.polydium.irisvk.irisextra;

import com.google.common.collect.ImmutableSet;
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
    private static final Set<String> TERRAIN = ImmutableSet.<String>builder().addAll(SOLID).addAll(CUTOUT).build();

    private static volatile ShadowBackFaceCullingState mode = SettingsManager.SHADOW_BACK_FACE_CULLING.getValue();
    private static volatile Set<String> culled = culledBy(mode);

    private static int visibleFaces = ModelQuadFacing.ALL;
    private static int batchKey = -1;

    private ShadowFaceCulling() {
    }

    public static boolean culls(RenderPipeline pipeline) {
        return culled.contains(pipeline.getLocation().getPath());
    }

    public static int visibleFaces() {
        return visibleFaces;
    }

    public static boolean beginShadowPass() {
        int key = mode.ordinal() << ModelQuadFacing.COUNT;
        if (!culled.isEmpty()) {
            Matrix4f modelView = ShadowRenderer.MODELVIEW;
            visibleFaces = 1 << ModelQuadFacing.UNASSIGNED.ordinal()
                    | facesTowards(modelView.m02(), ModelQuadFacing.POS_X, ModelQuadFacing.NEG_X)
                    | facesTowards(modelView.m12(), ModelQuadFacing.POS_Y, ModelQuadFacing.NEG_Y)
                    | facesTowards(modelView.m22(), ModelQuadFacing.POS_Z, ModelQuadFacing.NEG_Z);
            key |= visibleFaces;
        }
        if (key == batchKey) return false;
        batchKey = key;
        return true;
    }

    private static int facesTowards(float light, ModelQuadFacing positive, ModelQuadFacing negative) {
        return (light > -EPSILON ? 1 << positive.ordinal() : 0) | (light < EPSILON ? 1 << negative.ordinal() : 0);
    }

    public static void settingsSaved() {
        ShadowBackFaceCullingState saved = SettingsManager.SHADOW_BACK_FACE_CULLING.getValue();
        if (saved == mode) return;
        mode = saved;
        culled = culledBy(saved);
        if (!Iris.isPackInUseQuick()) return;
        try {
            Iris.reload();
        } catch (IOException e) {
            Iris.logger.error("Failed to reload shaders after changing shadow face culling", e);
        }
    }

    private static Set<String> culledBy(ShadowBackFaceCullingState mode) {
        return switch (mode) {
            case DISABLED -> Set.of();
            case CUTOUT_TERRAIN_ONLY -> CUTOUT;
            case TERRAIN -> TERRAIN;
        };
    }
}
