package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.mojang.blaze3d.systems.RenderSystem
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

object EtfSubmitDataPool {
    private const val CAPACITY = 4096
    private val DATA = arrayOfNulls<Any>(CAPACITY)
    private val MOUNTED_STATE: MethodHandle?

    // the next two are only null when MOUNTED_STATE is
    private val SET_BACKUP_STATE: MethodHandle?
    private val GET_DATA: MethodHandle?
    private var size = 0
    private var next = 0

    init {
        var mounted: MethodHandle? = null
        var setBackup: MethodHandle? = null
        var getData: MethodHandle? = null
        if (Mods.loaded("entity_texture_features")) {
            try {
                val loader = EtfSubmitDataPool::class.java.classLoader
                val pkg = "traben.entity_texture_features.features.state."
                val data = Class.forName("${pkg}ETFSubmitData", false, loader)
                val state = Class.forName("${pkg}ETFEntityRenderState", false, loader)
                var fields = 0
                for (field in data.declaredFields)
                    if (!Modifier.isStatic(field.modifiers))
                        fields++
                if (fields == 2) {
                    val lookup = MethodHandles.lookup()
                    mounted = lookup.findStatic(Class.forName("${pkg}ETFState", false, loader), "state", MethodType.methodType(state))
                        .asType(MethodType.methodType(Any::class.java))
                    setBackup = lookup.findSetter(data, "backupState", state).asType(MethodType.methodType(Void.TYPE, Any::class.java, Any::class.java))
                    getData = lookup.findGetter(data, "data", Map::class.java).asType(MethodType.methodType(Map::class.java, Any::class.java))
                } else {
                    LoggerFactory.getLogger("polydium/perf").info("ETF submit data pool disabled: ETFSubmitData has {} fields", fields)
                }
            } catch (e: ReflectiveOperationException) {
                mounted = null
                LoggerFactory.getLogger("polydium/perf").info("ETF submit data pool disabled: {}", e.toString())
            } catch (e: RuntimeException) {
                mounted = null
                LoggerFactory.getLogger("polydium/perf").info("ETF submit data pool disabled: {}", e.toString())
            }
        }
        MOUNTED_STATE = mounted
        SET_BACKUP_STATE = setBackup
        GET_DATA = getData
    }

    @JvmStatic fun acquire(): Any? {
        if (MOUNTED_STATE == null || next == size || !RenderSystem.isOnRenderThread())
            return null
        val data = DATA[next++]
        SET_BACKUP_STATE.uncheckedCast<MethodHandle>().invokeExact(data, MOUNTED_STATE.invokeExact())
        return data
    }

    @JvmStatic fun created(data: Any) {
        if (MOUNTED_STATE != null && next == size && size < CAPACITY && RenderSystem.isOnRenderThread()) {
            DATA[size++] = data
            next = size
        }
    }

    @JvmStatic fun recycle() {
        try {
            for (i in 0 until next) {
                SET_BACKUP_STATE.uncheckedCast<MethodHandle>().invokeExact(DATA[i], null as Any?)
                (GET_DATA.uncheckedCast<MethodHandle>().invokeExact(DATA[i]) as MutableMap<*, *>).clear()
            }
        } catch (e: Throwable) {
            throw IllegalStateException(e)
        }
        next = 0
    }
}
//?}
