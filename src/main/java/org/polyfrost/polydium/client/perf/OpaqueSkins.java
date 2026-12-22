package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Downloaded skins that look the same without blending. Render thread only. A mark ends when its texture is
 * replaced, released or uploaded again, and holds render types only, never a texture or an entity.
 */
public final class OpaqueSkins {
    private static final int SIZE = 64;
    private static final Map<Identifier, RenderType> TRANSLUCENT = new HashMap<>();
    private static final Map<RenderType, RenderType> CUTOUT = new IdentityHashMap<>();

    private OpaqueSkins() {
    }

    public static boolean isSkin(Identifier id) {
        return id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && id.getPath().contains("skins/");
    }

    /** Returns whether the skin was marked. */
    public static boolean mark(Identifier id, NativeImage image) {
        forget(id);

        if (!isSkin(id) || image.getWidth() != SIZE || image.getHeight() != SIZE || !isOpaqueOrClear(image.getPixels()))
            return false;

        RenderType translucent = RenderTypes.entityTranslucent(id);
        TRANSLUCENT.put(id, translucent);
        CUTOUT.put(translucent, RenderTypes./*? if >= 26.1 {*/entityCutout/*?} else {*//*entityCutoutNoCull*//*?}*/(id));
        return true;
    }

    public static void forget(Identifier id) {
        RenderType translucent = TRANSLUCENT.remove(id);
        if (translucent != null)
            CUTOUT.remove(translucent);
    }

    public static boolean isOpaqueOrClear(int[] argb) {
        for (int pixel : argb) {
            int alpha = pixel >>> 24;
            if (alpha != 0 && alpha != 255)
                return false;
        }
        return true;
    }

    public static RenderType withoutBlending(RenderType type, int tint) {
        if (tint >>> 24 != 255)
            return type;

        RenderType cutout = CUTOUT.get(type);
        return cutout == null || layersTransparency() || IrisShaders.packInUse() ? type : cutout;
    }

    // These modes give translucent draws their own depth handling, so the two render types differ in more than blending.
    private static boolean layersTransparency() {
        //? if >= 26.3 {
        return Minecraft.getInstance().gameRenderer.useImprovedTransparency();
        //?} else if >= 26.2 {
        /*return Minecraft.getInstance().gameRenderer.gameRenderState().useShaderTransparency();
        *///?} else
        //return Minecraft.useShaderTransparency();
    }
}
//?}
