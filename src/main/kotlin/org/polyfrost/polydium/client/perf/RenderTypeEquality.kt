package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import com.mojang.renderpearl.util.ScissorState
import it.unimi.dsi.fastutil.Hash
import net.minecraft.client.renderer.rendertype.PreparedRenderType

import java.util.Objects

object RenderTypeEquality {
    @JvmField val STRATEGY: Hash.Strategy<PreparedRenderType> = object : Hash.Strategy<PreparedRenderType> {
        override fun hashCode(type: PreparedRenderType?): Int = if (type == null) 0 else hash(type)

        override fun equals(a: PreparedRenderType?, b: PreparedRenderType?): Boolean = a === b || (a != null && b != null && same(a, b))
    }

    @JvmStatic fun same(a: PreparedRenderType, b: PreparedRenderType): Boolean {
        //? if >= 26.4 {
        // Iris extends equals with its render wrapper
        return a.equals(b)
        //?} else {
        /*return a.pipeline() === b.pipeline()
            && sameScissor(a.scissorState(), b.scissorState())
            && a.dynamicTransforms() == b.dynamicTransforms()
            //? if >= 26.3 {
            && a.oitPipelineSet() == b.oitPipelineSet()
            && a.name() == b.name()
            //?} else {
            /^&& a.outputTarget() == b.outputTarget()
            ^///?}
            && a.textures() == b.textures()
        *///?}
    }

    @JvmStatic fun hash(type: PreparedRenderType): Int {
        //? if >= 26.4 {
        var hash = Objects.hashCode(type.pipelineProvider())
        //?} else {
        /*var hash = System.identityHashCode(type.pipeline())
        hash = 31 * hash + scissorHash(type.scissorState())
        *///?}
        hash = 31 * hash + Objects.hashCode(type.dynamicTransforms())
        return 31 * hash + Objects.hashCode(type.textures())
    }

    @JvmStatic fun sameScissor(a: ScissorState?, b: ScissorState?): Boolean {
        if (a === b)
            return true
        if (a == null || b == null || a.enabled() != b.enabled())
            return false
        return !a.enabled() || (a.x() == b.x() && a.y() == b.y() && a.width() == b.width() && a.height() == b.height())
    }

    @JvmStatic fun scissorHash(state: ScissorState?): Int {
        if (state == null || !state.enabled())
            return 0
        return 31 * (31 * (31 * (31 + state.x()) + state.y()) + state.width()) + state.height()
    }
}
//?}
