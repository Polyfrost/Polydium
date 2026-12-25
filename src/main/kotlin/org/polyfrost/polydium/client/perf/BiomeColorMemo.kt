package org.polyfrost.polydium.client.perf

//? if < 1.21.11 {
/*import com.mojang.blaze3d.systems.RenderSystem
import java.lang.ref.WeakReference
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3

class BiomeColorMemo private constructor() {
    private var level = WeakReference<Level>(null)
    private var x = 0.0
    private var y = 0.0
    private var z = 0.0
    private var gameTime = 0L
    private var dayTime = 0L
    private var result: Vec3? = null

    fun get(level: Level, pos: Vec3): Vec3? {
        val result = this.result
        if (result == null || !RenderSystem.isOnRenderThread() || pos.x != this.x || pos.y != this.y || pos.z != this.z
                || level.gameTime != this.gameTime || level.dayTime != this.dayTime || !this.level.refersTo(level)) {
            return null
        }
        return result
    }

    fun put(level: Level, pos: Vec3, result: Vec3): Vec3 {
        if (RenderSystem.isOnRenderThread()) {
            if (!this.level.refersTo(level)) {
                this.level = WeakReference(level)
            }
            this.x = pos.x
            this.y = pos.y
            this.z = pos.z
            this.gameTime = level.gameTime
            this.dayTime = level.dayTime
            this.result = result
        }
        return result
    }

    companion object {
        @JvmField val SKY = BiomeColorMemo()
        @JvmField val FOG = BiomeColorMemo()
    }
}
*///?}
