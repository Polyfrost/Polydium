package org.polyfrost.polydium.compat

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.Entity
import org.polyfrost.polydium.client.PolydiumToggles

class XaeroMinimapHudCache {
    private var lastRender = 0L
    private var lastKey = 0
    private var lastYaw = 0f

    fun reuse(key: Int, zooming: Boolean): Boolean {
        if (!PolydiumToggles.xaeroMinimapHudCache) return false
        val mc = Minecraft.getInstance()
        //? if >= 26.2 {
        val yaw = mc.gameRenderer.mainCamera().yRot()
        //?} else if >= 1.21.11 {
        /*val yaw = mc.gameRenderer.mainCamera.yRot()
        *///?} else {
        /*val yaw = mc.gameRenderer.mainCamera.yRot
        *///?}
        val interval = if (zooming || yaw != lastYaw || moved(mc.cameraEntity)) FRAME_NANOS else IDLE_NANOS
        val now = System.nanoTime()
        val elapsed = now - lastRender
        if (key == lastKey && elapsed < interval) return true
        lastRender = if (key == lastKey && elapsed < interval * 2) lastRender + interval else now
        lastKey = key
        lastYaw = yaw
        return false
    }

    private fun moved(camera: Entity?): Boolean = camera == null || camera.x != camera.xo || camera.z != camera.zo

    companion object {
        private const val FRAME_NANOS = 1_000_000_000L / 60
        private const val IDLE_NANOS = 1_000_000_000L / 20
    }
}
