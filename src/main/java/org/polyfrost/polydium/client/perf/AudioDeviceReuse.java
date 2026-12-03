package org.polyfrost.polydium.client.perf;

import net.fabricmc.loader.api.FabricLoader;

public final class AudioDeviceReuse {
    public static final boolean AVAILABLE = !FabricLoader.getInstance().isModLoaded("sound_physics_remastered");

    public static boolean reloading;
    public static boolean deviceChanging;

    private AudioDeviceReuse() {
    }
}
