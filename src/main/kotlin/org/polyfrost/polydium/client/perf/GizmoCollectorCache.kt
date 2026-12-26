package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.gizmos.GizmoCollector

object GizmoCollectorCache {
    private var renderCollector: GizmoCollector? = null

    @JvmStatic fun get(collector: ThreadLocal<*>): Any? = if (RenderSystem.isOnRenderThread()) renderCollector else collector.get()

    @JvmStatic fun set(value: Any) {
        if (RenderSystem.isOnRenderThread()) {
            renderCollector = value.uncheckedCast<GizmoCollector>()
        }
    }
}
//?}
