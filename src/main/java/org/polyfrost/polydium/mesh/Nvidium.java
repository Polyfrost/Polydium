/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/Nvidium.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh;

import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.mesh.config.NvidiumConfig;
import org.polyfrost.polydium.mesh.gl.NvidiumWorldRenderer;
//? if >= 26.2
import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 1.21.11 && < 26.2
/*import org.polyfrost.polydium.vulkan.VulkanActive;*/
//? if >= 1.21.11 {
import org.polyfrost.polydium.mesh.vk.VkMeshRenderer;
import org.polyfrost.polydium.mesh.vk.VkMeshSupport;
//?}
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.parameters.AlphaCutoffParameter;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Nvidium {
    public static final String MOD_VERSION = FabricLoader.getInstance().getModContainer("polydium")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
    public static final Logger LOGGER = LoggerFactory.getLogger("polydium/mesh");
    public static boolean IS_COMPATIBLE = false;
    public static boolean GL_COMPATIBLE = false;
    public static boolean GL_BARYCENTRIC = false;
    public static boolean IS_ENABLED = false;
    public static boolean IS_DEBUG = Boolean.getBoolean("polydium.mesh.debug");
    public static boolean SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER = true;
    public static boolean FORCE_DISABLE = false;
    public static boolean VULKAN = false;
    public static boolean LOCAL_READ = false;
    public static final String RESTART_REASON = "restart to apply";
    public static String MESH_UNSUPPORTED_REASON = null;
    public static volatile int lastDrawnSections = -1;
    public static volatile int evictions = 0;
    public static volatile int terrainUsedMB = 0;
    public static volatile long gpuFrames = 0L;
    public static volatile long gpuCompactNanos = 0L;
    public static volatile long gpuDrawNanos = 0L;

    public static NvidiumConfig config = NvidiumConfig.loadOrCreate();

    public static void updateIsEnabled() {
        //? if >= 26.2 {
        VULKAN = "Vulkan".equals(RenderSystem.getDevice().getDeviceInfo().backendName());
        //?} else if >= 1.21.11
        /*VULKAN = VulkanActive.active;*/
        //? if >= 1.21.11 {
        IS_COMPATIBLE = VULKAN ? VkMeshSupport.supported() : GL_COMPATIBLE;
        //?} else
        /*IS_COMPATIBLE = GL_COMPATIBLE;*/
        IS_ENABLED = !FORCE_DISABLE && IS_COMPATIBLE && PolydiumToggles.meshTerrain && !IrisShaders.packInUse();
    }

    public static String offReason() {
        String reason;
        boolean usable = !FORCE_DISABLE && IS_COMPATIBLE;
        if (!PolydiumToggles.meshTerrain)
            reason = "turned off";
        else if (usable && IrisShaders.packInUse())
            reason = "shader pack in use";
        else if (usable && MESH_UNSUPPORTED_REASON == null)
            reason = "applies on world join or F3+A";
        else
            reason = MESH_UNSUPPORTED_REASON != null ? MESH_UNSUPPORTED_REASON : "unsupported";
        //? if >= 1.21.11 {
        if (!VULKAN && "missing NVIDIA GL extensions".equals(MESH_UNSUPPORTED_REASON))
            reason += ", AMD needs the Vulkan backend";
        //?}
        return "Mesh terrain: off (" + reason + ")";
    }

    public static String lowAlphaCutoff() {
        return "TINY".equals(AlphaCutoffParameter.values()[1].name()) ? "0.0001" : "0.1";
    }

    public static boolean sodiumVertexFormat() {
        return VULKAN || config.use_sodium_vertex_format;
    }

    public static MeshWorldRenderer createRenderer() {
        evictions = 0;
        terrainUsedMB = 0;
        gpuFrames = 0L;
        gpuCompactNanos = 0L;
        gpuDrawNanos = 0L;
        //? if >= 1.21.11 {
        if (VULKAN) {
            try {
                return new VkMeshRenderer();
            } catch (Throwable throwable) {
                LOGGER.error("Vulkan mesh terrain failed to start; Sodium draws terrain", throwable);
                MESH_UNSUPPORTED_REASON = "failed to start: " + throwable;
                IS_ENABLED = false;
                return null;
            }
        }
        //?}
        try {
            return new NvidiumWorldRenderer();
        } catch (Throwable throwable) {
            LOGGER.error("OpenGL mesh terrain failed to start; Sodium draws terrain", throwable);
            MESH_UNSUPPORTED_REASON = "failed to start: " + throwable;
            IS_ENABLED = false;
            FORCE_DISABLE = true;
            reloadTerrain();
            return null;
        }
    }

    public static String gpuTierReason(boolean nvidia, boolean intel, boolean integrated, String name) {
        if (Boolean.getBoolean("polydium.meshAnyGpu"))
            return null;
        if (nvidia && !name.contains("RTX"))
            return name + " is below RTX 20 series (opt in with -Dpolydium.meshAnyGpu=true)";
        if (intel)
            return "Intel mesh shaders are slower than Sodium (opt in with -Dpolydium.meshAnyGpu=true)";
        if (integrated)
            return "integrated GPU (opt in with -Dpolydium.meshAnyGpu=true)";
        return null;
    }

    public static void gpuTimed(long compactNanos, long drawNanos) {
        gpuCompactNanos += compactNanos;
        gpuDrawNanos += drawNanos;
        gpuFrames++;
    }

    public static void dropped(int count, String what) {
        evictions += count;
        if (FORCE_DISABLE)
            return;
        FORCE_DISABLE = true;
        MESH_UNSUPPORTED_REASON = "terrain memory full";
        LOGGER.warn("Mesh terrain dropped terrain: {}; Sodium draws terrain after a reload", what);
        reloadTerrain();
    }

    private static void reloadTerrain() {
        Minecraft minecraft = Minecraft.getInstance();
        //? if >= 26.2 {
        minecraft.schedule(minecraft.levelExtractor::allChanged);
        //?} else if >= 1.21.4 {
        /*minecraft.schedule(minecraft.levelRenderer::allChanged);
        *///?} else
        /*minecraft.tell(minecraft.levelRenderer::allChanged);*/
    }
}
