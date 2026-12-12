package org.polyfrost.polydium.vulkan.sodium;

import com.mojang.renderpearl.api.buffers.GpuBuffer;

public interface VkBacked {
    GpuBuffer polydium$gpu();

    void polydium$gpu(GpuBuffer buffer);
}
