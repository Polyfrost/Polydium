package org.polyfrost.polydium.compat;

//? if >= 26.3 && iris {
/*import com.mojang.renderpearl.api.textures.GpuTexture;
import net.irisshaders.iris.pbr.TextureTracker;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class IrisTextureLookup {
    private static final MethodHandle BY_ID;
    private static final MethodHandle BOUND;
    private static final MethodHandle BY_TEXTURE;

    static {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        MethodHandle byId = null;
        MethodHandle bound = null;
        MethodHandle byTexture = null;
        try {
            byId = lookup.findVirtual(TextureTracker.class, "getTexture", MethodType.methodType(AbstractTexture.class, int.class));
        } catch (ReflectiveOperationException ignored) {
            try {
                bound = lookup.findVirtual(TextureTracker.class, "getBoundTexture", MethodType.methodType(GpuTexture.class));
                byTexture = lookup.findVirtual(TextureTracker.class, "getTexture", MethodType.methodType(AbstractTexture.class, GpuTexture.class));
            } catch (ReflectiveOperationException e) {
                bound = null;
                LoggerFactory.getLogger("polydium/perf").warn("Unknown Iris TextureTracker API", e);
            }
        }
        BY_ID = byId;
        BOUND = bound;
        BY_TEXTURE = byTexture;
    }

    private IrisTextureLookup() {
    }

    public static AbstractTexture albedo(int albedoId) {
        try {
            if (BY_ID != null) {
                return (AbstractTexture) BY_ID.invokeExact(TextureTracker.INSTANCE, albedoId);
            }
            if (BOUND == null) {
                return null;
            }
            GpuTexture texture = (GpuTexture) BOUND.invokeExact(TextureTracker.INSTANCE);
            return texture == null ? null : (AbstractTexture) BY_TEXTURE.invokeExact(TextureTracker.INSTANCE, texture);
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
*///?}
