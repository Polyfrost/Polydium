package org.polyfrost.polydium.client.perf;

//? if >= 1.21.5 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuDevice;
//?} else
/*import com.mojang.blaze3d.platform.GlUtil;*/

import java.util.Locale;

/** Whether the game runs on NVIDIA's OpenGL driver, for changes that gain nothing or lose FPS on others. Render thread only. */
public final class NvidiaGl {
    private static Boolean active;

    private NvidiaGl() {
    }

    /** False until the device is up. */
    public static boolean active() {
        if (active != null)
            return active;
        //? if >= 1.21.5 {
        GpuDevice device = RenderSystem.tryGetDevice();
        if (device == null)
            return false;
        //?}
        //? if >= 26.2 {
        active = matches(device.getDeviceInfo().backendName(), device.getDeviceInfo().vendorName());
        //?} else if >= 1.21.5 {
        /*active = matches(device.getBackendName(), device.getVendor());
        *///?} else
        /*active = matches("OpenGL", GlUtil.getVendor());*/
        return active;
    }

    static boolean matches(String backend, String vendor) {
        return "OpenGL".equals(backend) && vendor != null && vendor.toLowerCase(Locale.ROOT).contains("nvidia");
    }
}
