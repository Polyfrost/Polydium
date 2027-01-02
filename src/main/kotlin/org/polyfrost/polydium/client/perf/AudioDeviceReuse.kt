package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import net.fabricmc.loader.api.FabricLoader

object AudioDeviceReuse {
    @JvmField val AVAILABLE: Boolean = !FabricLoader.getInstance().isModLoaded("sound_physics_remastered")

    @JvmField var reloading = false

    @JvmField var deviceChanging = false
}
//?}
