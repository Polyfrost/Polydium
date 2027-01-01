package org.polyfrost.polydium.client

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import org.polyfrost.polydium.client.perf.PerfClock
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileCommand
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.early.LunarGuard
//? if >= 26.3
import org.polyfrost.polydium.client.perf.KeptDensityPools
//? if >= 1.21.11 && < 26.2
/*import org.polyfrost.polydium.vulkan.IrisVulkan*/

class PolydiumClient : ClientModInitializer {
    override fun onInitializeClient() {
        LunarGuard.check()
        ClientTickEvents.END_CLIENT_TICK.register {
            PerfClock.tick += 1
            VulkanPrompt.tick(it)
            //? if >= 26.3
            KeptDensityPools.releaseIdle()
        }

        PolydiumConfig.preload()
        if (GpuProfileFlag.ENABLED) GpuProfileCommand.register()
        //? if >= 1.21.11 && < 26.2
        /*IrisVulkan.init()*/
    }
}
