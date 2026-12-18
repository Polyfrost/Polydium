package org.polyfrost.polydium.mesh.vk;

//? if >= 1.21.11 {
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkQueryPoolCreateInfo;
import org.polyfrost.polydium.mesh.Nvidium;

import java.nio.LongBuffer;

final class VkMeshTimer {
    private static final int SLOTS = 4;
    private static final int QUERIES = 4;

    private final VkDevice device;
    private final long pool;
    private final boolean[] used = new boolean[SLOTS];
    private int slot;
    private boolean drawTimed;

    VkMeshTimer(VkDevice device) {
        this.device = device;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkQueryPoolCreateInfo info = VkQueryPoolCreateInfo.calloc(stack).sType$Default()
                .queryType(VK10.VK_QUERY_TYPE_TIMESTAMP).queryCount(SLOTS * QUERIES);
            LongBuffer handle = stack.mallocLong(1);
            int result = VK10.vkCreateQueryPool(device, info, null, handle);
            if (result != VK10.VK_SUCCESS)
                throw new IllegalStateException("vkCreateQueryPool failed: " + result);
            this.pool = handle.get(0);
        }
    }

    void beginFrame(VkCommandBuffer commandBuffer) {
        this.slot = (this.slot + 1) % SLOTS;
        int first = this.slot * QUERIES;
        if (this.used[this.slot])
            this.read(first);
        VK10.vkCmdResetQueryPool(commandBuffer, this.pool, first, QUERIES);
        this.used[this.slot] = true;
        this.drawTimed = false;
        VK10.vkCmdWriteTimestamp(commandBuffer, VK10.VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT, this.pool, first);
    }

    void endCompact(VkCommandBuffer commandBuffer) {
        VK10.vkCmdWriteTimestamp(commandBuffer, VK10.VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT, this.pool, this.slot * QUERIES + 1);
    }

    boolean beginDraw(VkCommandBuffer commandBuffer) {
        if (this.drawTimed || !this.used[this.slot])
            return false;
        this.drawTimed = true;
        VK10.vkCmdWriteTimestamp(commandBuffer, VK10.VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT, this.pool, this.slot * QUERIES + 2);
        return true;
    }

    void endDraw(VkCommandBuffer commandBuffer) {
        VK10.vkCmdWriteTimestamp(commandBuffer, VK10.VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT, this.pool, this.slot * QUERIES + 3);
    }

    private void read(int first) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer results = stack.mallocLong(QUERIES * 2);
            VK10.vkGetQueryPoolResults(this.device, this.pool, first, QUERIES, results, 16L,
                VK10.VK_QUERY_RESULT_64_BIT | VK10.VK_QUERY_RESULT_WITH_AVAILABILITY_BIT);
            for (int i = 0; i < QUERIES; i++) {
                if (results.get(i * 2 + 1) == 0L)
                    return;
            }
            long mask = VkMeshSupport.timestampBits >= 64 ? -1L : (1L << VkMeshSupport.timestampBits) - 1L;
            double period = VkMeshSupport.timestampPeriod;
            long compact = (long) (((results.get(2) - results.get(0)) & mask) * period);
            long draw = (long) (((results.get(6) - results.get(4)) & mask) * period);
            Nvidium.gpuTimed(compact, draw);
        }
    }

    void destroy() {
        VK10.vkDestroyQueryPool(this.device, this.pool, null);
    }
}
//?}
