package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//? if >= 26.3 {
import com.mojang.renderpearl.util.TextureViewAndSampler;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
//?} else {
/*import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
*///?}
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;

public final class VulkanPassPool {
    private static final int LIMIT = 8;
    private static final ArrayDeque<HashMap<?, ?>> MAPS = new ArrayDeque<>();
    private static final ArrayDeque<Object[]> SLOTS = new ArrayDeque<>();
    //? if >= 26.3
    private static final ArrayDeque<ReferenceArrayList<?>> LISTS = new ArrayDeque<>();
    private static final Object[] BINDINGS = new Object[64];
    private static int sweep;

    private VulkanPassPool() {
    }

    public interface Releasable {
        void polydium$release();
    }

    @SuppressWarnings({"unchecked", "NonApiType"}) // matches the concrete type the target or pool hands over
    public static <K, V> @Nullable HashMap<K, V> pollMap() {
        return RenderSystem.isOnRenderThread() ? (HashMap<K, V>) MAPS.pollFirst() : null;
    }

    @SuppressWarnings("NonApiType") // matches the concrete type the target or pool hands over
    public static void offer(HashMap<?, ?> map) {
        map.clear();
        if (MAPS.size() < LIMIT) {
            MAPS.addFirst(map);
        }
    }

    //? if >= 26.3 {
    @SuppressWarnings("unchecked") // pooled lists are empty, so any element type is safe
    public static <T> @Nullable ReferenceArrayList<T> pollList() {
        return RenderSystem.isOnRenderThread() ? (ReferenceArrayList<T>) LISTS.pollFirst() : null;
    }

    public static void offer(ReferenceArrayList<?> list) {
        list.clear();
        if (LISTS.size() < LIMIT) {
            LISTS.addFirst(list);
        }
    }
    //?}

    public static Object[] pollSlots() {
        Object[] slots = RenderSystem.isOnRenderThread() ? SLOTS.pollFirst() : null;
        return slots != null ? slots : VulkanDynamicState.NO_SLOTS;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static void offer(Object[] slots) {
        if (slots != VulkanDynamicState.NO_SLOTS && SLOTS.size() < LIMIT * 2) {
            Arrays.fill(slots, null);
            SLOTS.addFirst(slots);
        }
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static @Nullable Object binding(GpuTextureView view, Object sampler) {
        Object cached = BINDINGS[index(view, sampler)];
        return cached != null && view(cached) == view && sampler(cached) == sampler ? cached : null;
    }

    public static void remember(Object binding) {
        GpuTextureView view = view(binding);
        if (!view.isClosed()) {
            BINDINGS[index(view, sampler(binding))] = binding;
        }
    }

    public static void sweep() {
        int index = sweep++ & (BINDINGS.length - 1);
        Object binding = BINDINGS[index];
        if (binding != null && view(binding).isClosed()) {
            BINDINGS[index] = null;
        }
    }

    private static int index(Object view, Object sampler) {
        return (System.identityHashCode(view) * 31 + System.identityHashCode(sampler)) & (BINDINGS.length - 1);
    }

    private static GpuTextureView view(Object binding) {
        //? if >= 26.3 {
        return ((TextureViewAndSampler) binding).view();
        //?} else {
        /*return ((VulkanRenderPass.TextureViewAndSampler) binding).view;
        *///?}
    }

    private static Object sampler(Object binding) {
        //? if >= 26.3 {
        return ((TextureViewAndSampler) binding).sampler();
        //?} else {
        /*return ((VulkanRenderPass.TextureViewAndSampler) binding).sampler;
        *///?}
    }
}
//?}
