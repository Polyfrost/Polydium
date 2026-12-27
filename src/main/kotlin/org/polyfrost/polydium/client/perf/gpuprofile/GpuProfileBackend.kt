package org.polyfrost.polydium.client.perf.gpuprofile

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem
//? if >= 26.3 {
import com.mojang.renderpearl.api.device.DeviceInfo
//?} else
/*import com.mojang.blaze3d.systems.DeviceInfo*/
//?} elif >= 1.21.5 {
/*import com.mojang.renderpearl.api.device.GpuDevice
import com.mojang.blaze3d.systems.RenderSystem
*///?} else {
/*import com.mojang.blaze3d.platform.GlUtil
*///?}
//? if >= 1.21.11 && < 26.2 {
/*import org.polyfrost.polydium.vulkan.VulkanActive
import org.polyfrost.polydium.vulkan.VulkanProfilerStamps
*///?}

internal object GpuProfileBackend {
    @JvmStatic internal fun createStamps(size: Int): GpuStamps {
        //? if >= 26.2 {
        return PoolStamps(size)
        //?} elif >= 1.21.11 {
        /*return if (VulkanActive.active) VulkanProfilerStamps(size) else GlStamps(size)
        *///?} else {
        /*return GlStamps(size)
        *///?}
    }

    @JvmStatic internal fun describe(): MutableMap<String, String> {
        val out = LinkedHashMap<String, String>()
        val minecraft = Minecraft.getInstance()
        val loader = FabricLoader.getInstance()

        out.put("minecraft", version(loader, "minecraft"))
        out.put("polydium", version(loader, "polydium"))
        //? if >= 26.2 {
        val info = RenderSystem.getDevice().deviceInfo

        out.put("backend", info.backendName())
        out.put("gpu", info.name())
        out.put("vendor", info.vendorName())
        out.put("driver", info.driverInfo())
        //?} elif >= 1.21.5 {
        /*val device = RenderSystem.getDevice()

        out.put("backend", device.backendName)
        out.put("gpu", device.renderer)
        out.put("vendor", device.vendor)
        out.put("driver", device.version)
        *///?} else {
        /*out.put("backend", "OpenGL")
        out.put("gpu", GlUtil.getRenderer())
        out.put("vendor", GlUtil.getVendor())
        out.put("driver", GlUtil.getOpenGLVersion())
        *///?}
        //? if >= 1.21.11 && < 26.2
        /*out.put("polydium vk", if (VulkanActive.active) "active" else "off")*/
        out.put("resolution", "${minecraft.window.width}x${minecraft.window.height}")
        out.put("vsync", minecraft.options.enableVsync().get().toString())
        out.put("fps limit", minecraft.options.framerateLimit().get().toString())
        out.put("shader pack", irisPack())

        return out
    }

    @JvmStatic internal fun unsupported(environment: Map<String, String>): String? {
        if ("OpenGL" == environment["backend"] && environment.getOrDefault("gpu", "").startsWith("Apple"))
            return "Apple's OpenGL driver returns no GPU timestamps. Switch to Vulkan to profile on this Mac."

        return null
    }

    @JvmStatic internal fun passLevelOnly(environment: Map<String, String>): Boolean = environment.getOrDefault("driver", "").contains("MoltenVK") && environment.getOrDefault("gpu", "").startsWith("Apple")

    @JvmStatic private fun version(loader: FabricLoader, id: String): String = loader.getModContainer(id).map { mod -> mod.metadata.version.friendlyString }.orElse("?")

    @JvmStatic private fun irisPack(): String {
        if (!FabricLoader.getInstance().isModLoaded("iris"))
            return "iris not installed"

        try {
            val api = Class.forName("net.irisshaders.iris.api.v0.IrisApi")
            val instance = api.getMethod("getInstance").invoke(null)

            return if (java.lang.Boolean.TRUE == api.getMethod("isShaderPackInUse").invoke(instance)) "in use" else "off"
        } catch (ignored: ReflectiveOperationException) {
            return "unknown"
        } catch (ignored: LinkageError) {
            return "unknown"
        }
    }
}
