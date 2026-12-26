package org.polyfrost.polydium.client.perf

import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.VertexFormat
import org.slf4j.LoggerFactory
import org.spongepowered.asm.mixin.transformer.ClassInfo
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged

import java.lang.reflect.Method
import java.util.regex.Pattern

object DirectVertexBuffers {
    private const val SODIUM_MIXINS = "net.caffeinemc.mods.sodium."
    private const val OWN_MIXINS = "org.polyfrost.polydium."
    private const val IRIS_MIXINS = "net.irisshaders.iris.mixin.vertices."
    private val HARMLESS_MIXINS = setOf(
        "xaeroplus.mixin.client.mc.MixinBufferBuilder",
        "net.diebuddies.mixins.iris.MixinBufferBuilder",
        "fi.dy.masa.litematica.mixin.render.MixinBufferBuilder",
        "org.polyfrost.compose.minecraft.mixin.host.Mixin_HudDrawCounter",
        "net.irisshaders.batchedentityrendering.mixin.MixinBufferBuilder_SegmentRendering",
        "me.fzzyhmstrs.particle_core.mixins.BufferBuilderVertexMixin",
    )

    private val HANDLER = Pattern.compile("^\\w+\\$[a-z]{3}\\w{3}\\$.*")

    private var state = 0

    @JvmStatic fun reserve(writer: Any, format: VertexFormat, stride: Int, vertices: Int): Long {
        if (writer.javaClass !== BufferBuilder::class.java || !supported()) {
            return 0L
        }
        val target = writer.uncheckedCast<BufferBuilder>()
        if (target.format !== format || target.vertexSize != stride) {
            return 0L
        }
        //? if < 1.21.11 {
        /*// Iris splits batched triangle strips in endLastVertex, which a direct write skips
        if (target.mode != VertexFormat.Mode.QUADS) {
            return 0L
        }
        *///?}
        val bytes = vertices * stride
        val pointer = target.buffer.reserve(bytes)
        target.vertices += vertices
        target.vertexPointer = pointer + bytes - stride
        target.elementsToFill = 0
        return pointer
    }

    @JvmStatic fun formatOf(writer: Any): VertexFormat? = if (writer is BufferBuilder) writer.format else null

    @JvmStatic fun harmless(mixin: String, method: Method): Boolean {
        return mixin.startsWith(OWN_MIXINS)
            || HARMLESS_MIXINS.contains(mixin)
            || addsOnly(method.name)
            || accessorOnly(mixin)
            || mixin.startsWith(IRIS_MIXINS)
    }

    @JvmStatic fun addsOnly(name: String): Boolean = name.indexOf('$') > 0 && !HANDLER.matcher(name).matches()

    @JvmStatic private fun accessorOnly(mixin: String): Boolean {
        try {
            val info = ClassInfo.forName(mixin)
            return info != null && info.isInterface
        } catch (ignored: Throwable) {
            return false
        }
    }

    @JvmStatic private fun supported(): Boolean {
        if (state == 0) {
            state = if (scan()) 1 else -1
        }
        return state > 0
    }

    @JvmStatic private fun scan(): Boolean {
        var sodium = false
        try {
            for (method in BufferBuilder::class.java.declaredMethods) {
                val merged = method.getAnnotation(MixinMerged::class.java)
                if (merged == null) {
                    continue
                }
                val mixin = merged.mixin
                if (mixin.startsWith(SODIUM_MIXINS)) {
                    sodium = true
                } else if (!harmless(mixin, method)) {
                    LoggerFactory.getLogger("polydium/perf").info("Direct vertex writes disabled: BufferBuilder is modified by {}", mixin)
                    return false
                }
            }
        } catch (ignored: Throwable) {
            return false
        }
        return sodium
    }
}
