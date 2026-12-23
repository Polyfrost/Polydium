//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
//?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.slf4j.LoggerFactory;

//? if < 1.21.11
/*import java.nio.ByteBuffer;*/
import java.util.function.Function;

/**
 * Decides when the sun or the moon can be left out because its quad is entirely outside the view.
 *
 * The test uses the matrices of the draw itself: the model view just before it is uploaded, and the projection last written
 * to the buffer that is bound, so bobbing, zoom, FOV and the nausea and portal effects are all in it. A quad is only left out
 * when all four corners are beyond the same edge of the screen, or all behind the camera, by a margin. Whatever lies between
 * the corners is then out there too. Anything unknown (another projection buffer, a NaN) is drawn.
 *
 * A pack's own position_tex vertex shader may move the quad, so both are always drawn then, and also with
 * an Iris shader pack or a resource pack's custom sky.
 * Render thread only.
 */
public final class SunMoonCull {
    /** Part of a corner's distance by which it has to be outside. Far more than rounding, and too little to matter. */
    static final float MARGIN = 0.01f;
    static final String[] SHADERS = {
        "shaders/core/position_tex.vsh",
        //? if >= 1.21.11 {
        "shaders/include/projection.glsl", "shaders/include/dynamictransforms.glsl"
        //?} else
        /*"shaders/core/position_tex.json"*/
    };
    private static final String VANILLA_PACK = "vanilla";

    private static final Matrix4f COMBINED = new Matrix4f();
    //? if >= 1.21.11 {
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static GpuBufferSlice projectionBuffer;
    private static boolean customSky;
    //?}
    private static Boolean vanillaShaders;
    private static boolean logged;

    private SunMoonCull() {
    }

    //? if >= 1.21.11 {
    /** The level's projection as it goes to the GPU, and the buffer it is in. */
    public static void projection(Matrix4fc projection, GpuBufferSlice buffer) {
        customSky = false;
        projectionBuffer = PolydiumToggles.sunMoonCull ? buffer : null;
        if (projectionBuffer != null)
            PROJECTION.set(projection);
    }

    /** Skyboxify is drawing a resource pack's sky in this frame. */
    public static void customSky() {
        customSky = true;
    }

    /** modelView: the matrix that puts the quad from (-1, 0, -1) to (1, 0, 1) in the sky. */
    public static boolean skip(Matrix4fc modelView) {
        if (!PolydiumToggles.sunMoonCull || !NvidiaGl.active() || customSky || projectionBuffer == null || RenderSystem.getProjectionMatrixBuffer() != projectionBuffer)
            return false;
        PROJECTION.mul(modelView, COMBINED);
        return offScreen(COMBINED) && allowed();
    }
    //?} else {
    /*/^* mesh: the quad about to be drawn with the current matrices. ^/
    public static boolean skip(MeshData mesh) {
        MeshData.DrawState state = mesh.drawState();
        if (!PolydiumToggles.sunMoonCull || !NvidiaGl.active() || state.vertexCount() != 4 || state.mode() != VertexFormat.Mode.QUADS || state.format() != DefaultVertexFormat.POSITION_TEX)
            return false;
        RenderSystem.getProjectionMatrix().mul(RenderSystem.getModelViewMatrix(), COMBINED);
        ByteBuffer vertices = mesh.vertexBuffer();
        int stride = state.format().getVertexSize();
        int outside = -1;
        for (int i = 0; i < 4; i++) {
            int at = i * stride;
            outside &= outside(COMBINED, vertices.getFloat(at), vertices.getFloat(at + 4), vertices.getFloat(at + 8));
        }
        return outside != 0 && allowed();
    }
    *///?}

    /** Whether the quad from (-1, 0, -1) to (1, 0, 1) can't touch the screen. */
    static boolean offScreen(Matrix4fc combined) {
        return (outside(combined, -1, 0, -1) & outside(combined, 1, 0, -1) & outside(combined, 1, 0, 1) & outside(combined, -1, 0, 1)) != 0;
    }

    /** One bit per screen edge the point is beyond, and one for behind the camera. */
    static int outside(Matrix4fc m, float px, float py, float pz) {
        float x = m.m00() * px + m.m10() * py + m.m20() * pz + m.m30();
        float y = m.m01() * px + m.m11() * py + m.m21() * pz + m.m31();
        float w = m.m03() * px + m.m13() * py + m.m23() * pz + m.m33();
        float margin = MARGIN * (Math.abs(x) + Math.abs(y) + Math.abs(w));
        return (x > w + margin ? 1 : 0) | (x < -w - margin ? 2 : 0) | (y > w + margin ? 4 : 0) | (y < -w - margin ? 8 : 0) | (w < -margin ? 16 : 0);
    }

    private static boolean allowed() {
        if (IrisShaders.packInUse() || !vanillaShaders(SunMoonCull::packOf))
            return false;
        if (!logged) {
            logged = true;
            LoggerFactory.getLogger("polydium/perf").info("Skipping the sun and moon while they are off screen");
        }
        return true;
    }

    /** packOf: the pack a shader file comes from, or null when it is missing. Asked once per resource reload. */
    static boolean vanillaShaders(Function<String, String> packOf) {
        if (vanillaShaders == null) {
            boolean vanilla = true;
            for (String shader : SHADERS)
                vanilla &= VANILLA_PACK.equals(packOf.apply(shader));
            vanillaShaders = vanilla;
        }
        return vanillaShaders;
    }

    /** The shaders may now come from other packs. */
    public static void resourcesReloaded() {
        vanillaShaders = null;
    }

    private static String packOf(String shader) {
        return Minecraft.getInstance().getResourceManager().getResource(Identifier.withDefaultNamespace(shader))
                .map(Resource::sourcePackId).orElse(null);
    }
}
