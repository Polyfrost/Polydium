package org.polyfrost.polydium.client.perf

import net.minecraft.world.level.block.state.BlockState

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType

object ModernFixModelCache {
    private val RESET: MethodHandle? = find()

    @JvmStatic fun reset() {
        if (RESET == null) {
            return
        }
        try {
            RESET.invokeExact()
        } catch (ignored: Throwable) {
            // best effort: a failure here only means the optional feature stays off
        }
    }

    @JvmStatic private fun find(): MethodHandle? {
        try {
            if (!Class.forName("org.embeddedt.modernfix.duck.IModelHoldingBlockState").isAssignableFrom(BlockState::class.java)) {
                return null
            }
            val map = Class.forName("org.embeddedt.modernfix.dynresources.BlockStateModelMap")
            return MethodHandles.publicLookup().findStatic(map, "resetCache", MethodType.methodType(Void.TYPE))
        } catch (ignored: ReflectiveOperationException) {
            return null
        } catch (ignored: LinkageError) {
            return null
        }
    }
}
