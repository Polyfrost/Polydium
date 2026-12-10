package org.polyfrost.polydium.vulkan.sodium;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import net.minecraft.client.renderer.DynamicUniformStorage;
import org.polyfrost.polydium.compat.Mods;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.nio.ByteBuffer;

public final class SssVulkan {
    public static final String UNIFORM = "SssSaturation";

    private static final MethodHandle SATURATION;
    private static final MethodHandle SATURATION_THEN_FOG;
    public static final boolean LOADED;

    static {
        MethodHandle saturation = null;
        MethodHandle thenFog = null;
        if (Mods.loaded("shadesaturationslider")) {
            try {
                Class<?> config = Class.forName("me.cortex.sss.client.Config", true, SssVulkan.class.getClassLoader());
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                saturation = lookup.findStaticGetter(config, "SATURATION", float.class);
                thenFog = lookup.findStaticGetter(config, "SATURATION_THEN_FOG", boolean.class);
            } catch (ReflectiveOperationException e) {
                LoggerFactory.getLogger("polydium/vulkan").warn("Shade & Saturation Slider config not found, terrain saturation is off", e);
                saturation = null;
                thenFog = null;
            }
        }
        SATURATION = saturation;
        SATURATION_THEN_FOG = thenFog;
        LOADED = saturation != null;
    }

    private static DynamicUniformStorage<Block> storage;

    private SssVulkan() {
    }

    public static GpuBufferSlice slice() {
        if (storage == null) {
            storage = new DynamicUniformStorage<>("Shade & Saturation terrain uniforms", 16, 8);
        }
        return storage.writeUniform(new Block(multiplier()));
    }

    public static void endFrame() {
        if (storage != null) {
            storage.endFrame();
        }
    }

    private static float multiplier() {
        try {
            float saturation = (float) SATURATION.invokeExact();
            return (boolean) SATURATION_THEN_FOG.invokeExact() ? -saturation : saturation;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    private record Block(float multiplier) implements DynamicUniformStorage.DynamicUniform {
        @Override
        public void write(ByteBuffer buffer) {
            Std140Builder.intoBuffer(buffer).putFloat(this.multiplier).get();
        }
    }
}
