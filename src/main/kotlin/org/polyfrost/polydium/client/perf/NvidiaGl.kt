package org.polyfrost.polydium.client.perf

//? if >= 1.21.5 {
import com.mojang.blaze3d.systems.RenderSystem
//?} else
/*import com.mojang.blaze3d.platform.GlUtil*/

import java.util.Locale

/**
 * Whether the game runs on NVIDIA's OpenGL driver, for changes that gain nothing or lose FPS on others. Render thread only.
 */
object NvidiaGl {
    private var active: Boolean? = null

    /**
     * False until the device is up.
     */
    @JvmStatic fun active(): Boolean {
        val known = active
        if (known != null)
            return known
        //? if >= 1.21.5 {
        val device = RenderSystem.tryGetDevice() ?: return false
        //?}
        //? if >= 26.2 {
        val matches = matches(device.deviceInfo.backendName(), device.deviceInfo.vendorName())
        //?} else if >= 1.21.5 {
        /*val matches = matches(device.backendName, device.vendor)
        *///?} else
        /*val matches = matches("OpenGL", GlUtil.getVendor())*/
        active = matches
        return matches
    }

    internal fun matches(backend: String?, vendor: String?): Boolean = backend == "OpenGL" && vendor != null && vendor.lowercase(Locale.ROOT).contains("nvidia")
}
