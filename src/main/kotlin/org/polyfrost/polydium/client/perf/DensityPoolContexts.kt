package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import java.lang.invoke.MethodHandles
import java.lang.invoke.VarHandle
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext
import net.minecraft.world.level.levelgen.densityfunction.ScopedDensityBuffer

interface DensityPoolContexts {
    fun `polydium$track`(context: SamplerContext) {
        throw UnsupportedOperationException()
    }

    fun `polydium$closeContexts`() {
        throw UnsupportedOperationException()
    }
}

object DensityPoolCaches {
    private object Handles {
        @JvmField val CELLS: VarHandle

        @JvmField val BUFFER: VarHandle

        @JvmField val VOLUME: VarHandle

        init {
            try {
                val context = MethodHandles.privateLookupIn(SamplerContext::class.java, MethodHandles.lookup())
                val cellClass = Class.forName("${SamplerContext::class.java.name}\$CacheCell")
                val cell = MethodHandles.privateLookupIn(cellClass, MethodHandles.lookup())
                CELLS = context.findVarHandle(SamplerContext::class.java, "cacheCells", cellClass.arrayType())
                BUFFER = cell.findVarHandle(cellClass, "buffer", ScopedDensityBuffer::class.java)
                VOLUME = cell.findVarHandle(cellClass, "volume", Class.forName("net.minecraft.world.level.levelgen.densityfunction.DensityVolume"))
            } catch (e: ReflectiveOperationException) {
                throw ExceptionInInitializerError(e)
            }
        }
    }

    @JvmStatic fun closeCaches(context: SamplerContext) {
        val cells = (Handles.CELLS.get(context) as Array<*>?).uncheckedCast<Array<Any?>?>()
        if (cells == null) {
            return
        }
        for (cell in cells) {
            val buffer = Handles.BUFFER.get(cell) as ScopedDensityBuffer?
            if (buffer != null) {
                Handles.BUFFER.set(cell, null)
                Handles.VOLUME.set(cell, null)
                buffer.close()
            }
        }
    }
}
//?}
