package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.google.common.collect.ImmutableList;
import net.caffeinemc.mods.sodium.api.texture.SpriteUtil;
import net.caffeinemc.mods.sodium.client.model.quad.BakedQuadView;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3fc;
import org.polyfrost.polydium.compat.Mods;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;

// One list of quads of an item model, as the item mesh shader reads it. Six texels of four ints per quad:
//   0-3  one per corner: position, and a word of normal (3 bytes), tint slot (3 bits) and light emission (4 bits)
//   4-5  the texture coordinates of two corners each
public final class ItemMesh {
    static final int QUAD_TEXELS = 6;
    static final int QUAD_INTS = QUAD_TEXELS * 4;
    static final int MAX_TINTS = 4;

    private static final int NO_TINT = MAX_TINTS;
    private static final boolean SODIUM = Mods.loaded("sodium");

    // Why it is not drawn from the GPU, or null
    String reason = "new model";
    int[] data;
    int quadCount;
    int firstQuad;
    ItemMeshes.Type plain;
    ItemMeshes.Type glint;
    long lastSeen = -1L;
    int frames;
    private TextureAtlasSprite[] sprites;

    static String unsupported(List<BakedQuad> quads) {
        if (quads.isEmpty()) {
            return "empty model";
        }
        // The list stands for the model, so nobody may change it
        if (!(quads instanceof ImmutableList) && !quads.getClass().getName().startsWith("java.util.ImmutableCollections$")) {
            return "changeable model";
        }
        BakedQuad.MaterialInfo first = quads.get(0).materialInfo();
        RenderType type = first.itemRenderType();
        for (BakedQuad quad : quads) {
            if (quad.materialInfo().itemRenderType() != type) {
                return "several render types";
            }
            //? if >= 26.3 {
            if (quad.materialInfo().itemGlintRenderType() != first.itemGlintRenderType()) {
                return "several glint types";
            }
            //?}
            if (quad.materialInfo().tintIndex() >= MAX_TINTS) {
                return "more than " + MAX_TINTS + " tints";
            }
        }
        return null;
    }

    void bake(List<BakedQuad> quads) {
        List<TextureAtlasSprite> used = new ArrayList<>(2);
        int[] data = new int[quads.size() * QUAD_INTS];
        int at = 0;
        for (BakedQuad quad : quads) {
            BakedQuad.MaterialInfo material = quad.materialInfo();
            int tint = material.tintIndex() < 0 ? NO_TINT : material.tintIndex();
            int info = (tint | material.lightEmission() << 3) << 24;
            for (int corner = 0; corner < 4; corner++) {
                Vector3fc position = quad.position(corner);
                data[at + corner * 4] = Float.floatToRawIntBits(position.x());
                data[at + corner * 4 + 1] = Float.floatToRawIntBits(position.y());
                data[at + corner * 4 + 2] = Float.floatToRawIntBits(position.z());
                data[at + corner * 4 + 3] = (SODIUM ? Sodium.normal(quad, corner) : normal(quad)) & 0xFFFFFF | info;
                data[at + 16 + corner * 2] = Float.floatToRawIntBits(UVPair.unpackU(quad.packedUV(corner)));
                data[at + 17 + corner * 2] = Float.floatToRawIntBits(UVPair.unpackV(quad.packedUV(corner)));
            }
            at += QUAD_INTS;
            if (material.sprite() != null && !used.contains(material.sprite())) {
                used.add(material.sprite());
            }
        }
        this.data = data;
        this.quadCount = quads.size();
        this.sprites = used.toArray(TextureAtlasSprite[]::new);
    }

    private static int normal(BakedQuad quad) {
        Vector3fc normal = quad.direction().getUnitVec3f();
        return (int) (normal.x() * 127.0F) & 0xFF | ((int) (normal.y() * 127.0F) & 0xFF) << 8 | ((int) (normal.z() * 127.0F) & 0xFF) << 16;
    }

    // Sodium animates only the sprites it saw drawn since the last tick
    void markSprites() {
        if (SODIUM) {
            Sodium.mark(this.sprites);
        }
    }

    private static final class Sodium {
        private static final MethodHandle NORMAL = find("sodium$getAccurateNormal", "getAccurateNormal");

        // Renamed in 0.9.4
        private static MethodHandle find(String... names) {
            for (String name : names) {
                try {
                    return MethodHandles.lookup().findVirtual(BakedQuadView.class, name, MethodType.methodType(int.class, int.class));
                } catch (ReflectiveOperationException ignored) {
                }
            }
            throw new NoSuchMethodError("Sodium's quad normal");
        }

        // Of the corners, where vanilla takes the face's direction
        static int normal(BakedQuad quad, int corner) {
            try {
                return (int) NORMAL.invoke((BakedQuadView) (Object) quad, corner);
            } catch (Throwable t) {
                throw new IllegalStateException("Sodium's quad normal", t);
            }
        }

        static void mark(TextureAtlasSprite[] sprites) {
            for (TextureAtlasSprite sprite : sprites) {
                SpriteUtil.INSTANCE.markSpriteActive(sprite);
            }
        }
    }
}
//?}
