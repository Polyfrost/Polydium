package org.polyfrost.polydium.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.CustomValue;

@SuppressWarnings("PreferKotlin") // the mixin config plugin asks for loaded mods while Mixin is still being set up
public final class Mods {
    public static final boolean PARTICLE_CORE = loaded("particle_core");
    public static final boolean SERENE_SEASONS = loaded("sereneseasons");
    public static final boolean VULKANMOD = loaded("vulkanmod");
    public static final boolean DYNAMIC_LIGHTS = loaded("lambdynlights") || loaded("sodiumdynamiclights") || loaded("ryoamiclights");

    private Mods() {
    }

    public static boolean loaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    /**
     * Opt-in advertised only by Modern UI builds with the Polydium Vulkan bridge.
     */
    public static boolean modernUiSupportsPolydiumVulkan() {
        return FabricLoader.getInstance().getModContainer("modernui").map(mod -> {
            CustomValue capability = mod.getMetadata().getCustomValue("modernui:polydium_vulkan_bridge_v1");
            return capability != null && capability.getType() == CustomValue.CvType.BOOLEAN && capability.getAsBoolean();
        }).orElse(false);
    }

    public static boolean loadedBefore(String id, String version) {
        try {
            Version fixed = Version.parse(version);
            return FabricLoader.getInstance().getModContainer(id).map(mod -> mod.getMetadata().getVersion().compareTo(fixed) < 0).orElse(false);
        } catch (VersionParsingException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
