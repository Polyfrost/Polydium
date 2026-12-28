package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.GpuTextureView
//? if >= 26.3 {
import com.mojang.renderpearl.util.TextureViewAndSampler
import it.unimi.dsi.fastutil.objects.ReferenceArrayList
//?} else {
/*import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass
*///?}

import java.util.ArrayDeque
import java.util.Arrays

object VulkanPassPool {
    private const val LIMIT = 8
    private val MAPS = ArrayDeque<HashMap<*, *>>()
    private val SLOTS = ArrayDeque<Array<Any?>>()

    //? if >= 26.3
    private val LISTS = ArrayDeque<ReferenceArrayList<*>>()
    private val BINDINGS = arrayOfNulls<Any>(64)
    private var sweep = 0

    fun interface Releasable {
        fun `polydium$release`()
    }

    @Suppress("UNCHECKED_CAST") // matches the concrete type the target or pool hands over
    @JvmStatic fun <K, V> pollMap(): HashMap<K, V>? = if (RenderSystem.isOnRenderThread()) MAPS.pollFirst() as HashMap<K, V>? else null

    @JvmStatic fun offer(map: HashMap<*, *>) {
        map.clear()
        if (MAPS.size < LIMIT) {
            MAPS.addFirst(map)
        }
    }

    //? if >= 26.3 {
    @Suppress("UNCHECKED_CAST") // pooled lists are empty, so any element type is safe
    @JvmStatic fun <T> pollList(): ReferenceArrayList<T>? = if (RenderSystem.isOnRenderThread()) LISTS.pollFirst() as ReferenceArrayList<T>? else null

    @JvmStatic fun offer(list: ReferenceArrayList<*>) {
        list.clear()
        if (LISTS.size < LIMIT) {
            LISTS.addFirst(list)
        }
    }
    //?}

    @JvmStatic fun pollSlots(): Array<Any?> {
        val slots = if (RenderSystem.isOnRenderThread()) SLOTS.pollFirst() else null
        return slots ?: VulkanDynamicState.NO_SLOTS
    }

    @JvmStatic fun offer(slots: Array<Any?>) {
        if (slots !== VulkanDynamicState.NO_SLOTS && SLOTS.size < LIMIT * 2) {
            Arrays.fill(slots, null)
            SLOTS.addFirst(slots)
        }
    }

    @JvmStatic fun binding(view: GpuTextureView, sampler: Any): Any? {
        val cached = BINDINGS[index(view, sampler)]
        return if (cached != null && view(cached) === view && sampler(cached) === sampler) cached else null
    }

    @JvmStatic fun remember(binding: Any) {
        val view = view(binding)
        if (!view.isClosed) {
            BINDINGS[index(view, sampler(binding))] = binding
        }
    }

    @JvmStatic fun sweep() {
        val index = sweep++ and (BINDINGS.size - 1)
        val binding = BINDINGS[index]
        if (binding != null && view(binding).isClosed) {
            BINDINGS[index] = null
        }
    }

    @JvmStatic private fun index(view: Any, sampler: Any): Int = (System.identityHashCode(view) * 31 + System.identityHashCode(sampler)) and (BINDINGS.size - 1)

    @JvmStatic private fun view(binding: Any): GpuTextureView {
        //? if >= 26.3 {
        return binding.uncheckedCast<TextureViewAndSampler>().view()
        //?} else {
        /*return binding.uncheckedCast<VulkanRenderPass.TextureViewAndSampler>().view
        *///?}
    }

    @JvmStatic private fun sampler(binding: Any): Any {
        //? if >= 26.3 {
        return binding.uncheckedCast<TextureViewAndSampler>().sampler()
        //?} else {
        /*return binding.uncheckedCast<VulkanRenderPass.TextureViewAndSampler>().sampler
        *///?}
    }
}
//?}
