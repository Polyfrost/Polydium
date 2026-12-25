package org.polyfrost.polydium.client.perf

//? if >= 1.21.5 && < 26.4 {
/*import net.fabricmc.loader.api.FabricLoader
import net.irisshaders.iris.api.v0.IrisApi

object MainClearCompat {
    private val IRIS = FabricLoader.getInstance().isModLoaded("iris")

    @JvmStatic fun worldClearReplaced(): Boolean = IRIS && Iris.packInUse()

    private object Iris {
        @JvmStatic fun packInUse(): Boolean = IrisApi.getInstance().isShaderPackInUse
    }
}
*///?}
