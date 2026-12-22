package org.polyfrost.polydium.client.perf

import com.mojang.blaze3d.systems.RenderSystem
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

import java.lang.invoke.MethodHandles
import java.lang.invoke.VarHandle

object CallbackInfoPool {
    private val CANCELLED: VarHandle? = cancelledHandle()
    private val POOL = arrayOfNulls<CallbackInfo>(64)
    private var depth = 0

    @JvmStatic private fun cancelledHandle(): VarHandle? {
        try {
            return MethodHandles.privateLookupIn(CallbackInfo::class.java, MethodHandles.lookup()).findVarHandle(CallbackInfo::class.java, "cancelled", Boolean::class.java)
        } catch (ignored: ReflectiveOperationException) {
            return null
        } catch (ignored: RuntimeException) {
            return null
        }
    }

    @JvmStatic fun acquire(id: String): CallbackInfo {
        if (CANCELLED == null || depth == POOL.size || !RenderSystem.isOnRenderThread())
            return CallbackInfo(id, true)

        var info = POOL[depth]
        if (info == null || info.id !== id)
            {
                info = CallbackInfo(id, true)
                POOL[depth] = info
            } else
            CANCELLED.set(info, false)
        depth++
        return info
    }

    @JvmStatic fun release(info: CallbackInfo): Boolean {
        if (depth > 0 && POOL[depth - 1] === info)
            depth--
        return info.isCancelled
    }
}
