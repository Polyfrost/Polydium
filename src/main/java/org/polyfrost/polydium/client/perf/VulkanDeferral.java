package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass.RenderArea;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDebug;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.checkpoints.CheckpointExtension;
//?} else {
/*import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanDebug;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer;
import org.polyfrost.polydium.vulkan.VulkanGpuTexture;
import org.polyfrost.polydium.vulkan.VulkanGpuTextureView;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension;
import org.polyfrost.polydium.vulkan.compat.RenderArea;
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor;
*///?}
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler;
//? if >= 26.2
import org.polyfrost.polydium.mixin.client.perf.vulkan.MixinVulkanTextureViewsAccessor;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRDynamicRendering;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkClearAttachment;
import org.lwjgl.vulkan.VkClearRect;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkImageMemoryBarrier2;
import org.lwjgl.vulkan.VkMemoryBarrier2;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;
//? if >= 26.4 {
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkFramebufferCreateInfo;
import org.lwjgl.vulkan.VkRenderPassBeginInfo;
import org.lwjgl.vulkan.VkSubpassBeginInfo;
import org.lwjgl.vulkan.VkSubpassEndInfo;
import java.nio.LongBuffer;
//?}

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class VulkanDeferral {
    private static final long COLOR_STAGE = KHRSynchronization2.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT_KHR;
    private static final long COLOR_ACCESS = KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_READ_BIT_KHR | KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT_KHR;
    private static final long DEPTH_STAGES = KHRSynchronization2.VK_PIPELINE_STAGE_2_EARLY_FRAGMENT_TESTS_BIT_KHR | KHRSynchronization2.VK_PIPELINE_STAGE_2_LATE_FRAGMENT_TESTS_BIT_KHR;
    private static final long DEPTH_ACCESS = KHRSynchronization2.VK_ACCESS_2_DEPTH_STENCIL_ATTACHMENT_READ_BIT_KHR | KHRSynchronization2.VK_ACCESS_2_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT_KHR;

    private final Host host;
    private static int nvidia;
    private final PendingRanges pendingRanges = new PendingRanges();
    private int deferDepth;
    private final Reference2ObjectOpenHashMap<GpuTexture, Clear> clears = new Reference2ObjectOpenHashMap<>();
    private boolean barrierPending;
    private long uploadBuffer;
    private long uploadStart;
    private long uploadEnd;
    private long readBuffer;
    private long readStart;
    private long readEnd;
    private VulkanRenderPass suspendedPass;
    private RenderPassDescriptor suspendedDescriptor;
    private RenderPassDescriptor openDescriptor;
    private boolean openPassContinued;
    private boolean openPassSampledAttachment;
    private boolean endingSuspendedPass;
    private final Reference2IntOpenHashMap<GpuTexture> layouts = new Reference2IntOpenHashMap<>();

    private record Clear(Vector4fc color, double depth) {
    }

    public interface Host {
        VkCommandBuffer polydium$currentCommandBuffer();

        VulkanRenderPass polydium$currentRenderPass();

        void polydium$setCurrentRenderPass(VulkanRenderPass pass);

        VulkanDevice polydium$device();

        CheckpointExtension.CheckpointStorage polydium$checkpointStorage();

        void polydium$clearColorUnsynced(MemoryStack stack, GpuTexture colorTexture, Vector4fc clearColor);

        void polydium$clearDepthUnsynced(MemoryStack stack, GpuTexture depthTexture, double clearDepth);

        void polydium$memoryBarrier(MemoryStack stack);

        void polydium$sampled(GpuTextureView view);

        void polydium$submitRenderPass();

        //? if < 26.4 {
        /*boolean polydium$dynamicRendering();

        void polydium$beginLegacyRenderPass(MemoryStack stack, RenderPassDescriptor descriptor, VkRect2D renderArea);
        *///?}

        default VkCommandBuffer polydium$commandBuffer() {
            return this.polydium$currentCommandBuffer();
        }

        default void polydium$general(GpuTexture texture) {
        }

        default int polydium$transferSource(GpuTexture texture) {
            this.polydium$general(texture);
            return VK10.VK_IMAGE_LAYOUT_GENERAL;
        }

        /**
         * Whether descriptor writes take image layouts from {@link #polydium$sampledLayout}. Otherwise they all say GENERAL.
         */
        default boolean polydium$readOnlySampling() {
            return false;
        }

        default int polydium$sampledLayout(GpuTexture texture) {
            return VK10.VK_IMAGE_LAYOUT_GENERAL;
        }
    }

    public VulkanDeferral(Host host) {
        this.host = host;
        this.layouts.defaultReturnValue(VK10.VK_IMAGE_LAYOUT_GENERAL);
    }

    public void flushBeforeCommand() {
        if (this.endingSuspendedPass) {
            return;
        }
        this.endSuspendedPass();
        if (this.deferDepth == 0) {
            if (!persistLayouts()) {
                this.flushClears();
            }
            this.flushBarrier();
        }
    }

    public void touched(GpuTexture texture) {
        if (texture != null && this.clears.containsKey(texture)) {
            this.flushClears(pending -> pending == texture);
        }
    }

    public void flushBeforeEnd() {
        this.endSuspendedPass();
        // Later command buffers run after this one on the same queue, so a held clear can still fold into
        // the next frame's pass. Gnetum clears its back buffer after the last use in a frame.
        if (persistLayouts()) {
            this.clears.keySet().removeIf(VulkanDeferral::released);
        } else {
            this.flushClears();
        }
        this.flushBarrier();
    }

    public void deferDepthClear(GpuTexture depthTexture, double clearDepth) {
        if (GpuProfileFlag.ENABLED)
            GpuProfiler.discard();
        if (!persistLayouts()) {
            this.flushClears();
        }
        this.clears.put(depthTexture, new Clear(null, clearDepth));
    }

    public void deferColorClear(GpuTexture colorTexture, Vector4fc clearColor) {
        if (GpuProfileFlag.ENABLED)
            GpuProfiler.discard();
        if (!persistLayouts()) {
            this.flushClears();
        }
        this.clears.put(colorTexture, new Clear(new Vector4f(clearColor), 0.0));
    }

    public void deferPairedDepthClear(GpuTexture depthTexture, double clearDepth) {
        if (GpuProfileFlag.ENABLED)
            GpuProfiler.discard();
        this.clears.put(depthTexture, new Clear(null, clearDepth));
    }

    public RenderPassDescriptor clearOnLoad(RenderPassDescriptor descriptor) {
        if (this.clears.isEmpty()) {
            return descriptor;
        }
        if (this.canContinue(descriptor)) {
            return descriptor;
        }

        RenderArea area = area(descriptor);
        //? if >= 26.4 {
        List<RenderPassDescriptor.Attachment> attachments = new ArrayList<>(descriptor.attachments());
        for (int index = 0; index < attachments.size(); index++) {
            RenderPassDescriptor.Attachment attachment = attachments.get(index);
            GpuTextureView view = attachment.textureView();
            GpuTexture texture = view.texture();
            Clear pending = this.clears.get(texture);
            if (pending == null || !coversTexture(view, texture, area) || hasStencil(texture)) {
                continue;
            }
            if (attachment.load() && attachment.clearValue() == null) {
                RenderPassDescriptor.Attachment.ClearValue clear = pending.color() != null
                    ? new RenderPassDescriptor.Attachment.ClearValue(pending.color(), 0.0F, (byte) 0)
                    : new RenderPassDescriptor.Attachment.ClearValue(new Vector4f(), (float) pending.depth(), (byte) 0);
                attachments.set(index, new RenderPassDescriptor.Attachment(view, true, attachment.store(), clear));
            }
            this.clears.remove(texture);
        }
        //?} else {
        /*List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> colors = new ArrayList<>(descriptor.colorAttachments());
        RenderPassDescriptor.Attachment<OptionalDouble> depth = descriptor.depthAttachment();
        for (int index = 0; index < colors.size(); index++) {
            RenderPassDescriptor.Attachment<Optional<Vector4fc>> color = colors.get(index);
            Clear pending = color == null ? null : this.clears.get(color.textureView().texture());
            if (pending == null || !coversTexture(color.textureView(), color.textureView().texture(), area)) {
                continue;
            }
            if (color.clearValue().isEmpty()) {
                colors.set(index, new RenderPassDescriptor.Attachment<>(color.textureView(), Optional.of(pending.color())));
            }
            this.clears.remove(color.textureView().texture());
        }
        Clear pendingDepth = depth == null ? null : this.clears.get(depth.textureView().texture());
        if (pendingDepth != null && coversTexture(depth.textureView(), depth.textureView().texture(), area)) {
            if (depth.clearValue().isEmpty()) {
                depth = new RenderPassDescriptor.Attachment<>(depth.textureView(), OptionalDouble.of(pendingDepth.depth()));
            }
            this.clears.remove(depth.textureView().texture());
        }
        *///?}
        if (!persistLayouts()) {
            this.flushClears();
        } else {
            this.flushClears(texture -> attaches(descriptor, texture));
        }
        //? if >= 26.4 {
        return new RenderPassDescriptor(descriptor.label(), descriptor.layout(), attachments, area);
        //?} else {
        /*return replaced(descriptor, colors, depth, area);
        *///?}
    }

    //? if < 26.4 {
    /*private static RenderPassDescriptor replaced(RenderPassDescriptor descriptor, List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> colors, RenderPassDescriptor.Attachment<OptionalDouble> depth, RenderArea area) {
        //? if >= 26.3 {
        return new RenderPassDescriptor(descriptor.label(), colors, depth, area);
        //?} else {
        /^RenderPassDescriptor replaced = RenderPassDescriptor.create(descriptor.label());
        replaced.colorAttachments = colors;
        replaced.depthAttachment = depth;
        replaced.renderArea = area;
        return replaced;
        ^///?}
    }
    *///?}

    public VulkanRenderPass continueSuspendedPass(RenderPassDescriptor descriptor) {
        if (!this.canContinue(descriptor)) {
            if (RenderPassStats.ENABLED && this.suspendedPass != null) {
                RenderPassStats.refused(this.suspendedPass.getLabel(), descriptor.label(), this.barrierPending ? "upload barrier pending" : "attachments, area or clear differ");
            }
            return null;
        }
        if (RenderPassStats.ENABLED) {
            RenderPassStats.merged();
        }

        //? if >= 26.4 {
        RenderPassDescriptor.Attachment depthAttachment = depthAttachment(descriptor);
        OptionalDouble depthClear = depthAttachment == null || depthAttachment.clearValue() == null ? OptionalDouble.empty() : OptionalDouble.of(depthAttachment.clearValue().depth());
        GpuTextureView depthView = depthAttachment == null ? null : depthAttachment.textureView();
        //?} else {
        /*OptionalDouble depthClear = descriptor.depthAttachment() == null ? OptionalDouble.empty() : descriptor.depthAttachment().clearValue();
        GpuTextureView depthView = descriptor.depthAttachment() == null ? null : descriptor.depthAttachment().textureView();
        *///?}
        Clear pendingDepth = depthView == null ? null : this.clears.remove(depthView.texture());
        if (pendingDepth != null && depthClear.isEmpty()) {
            depthClear = OptionalDouble.of(pendingDepth.depth());
        }

        VkCommandBuffer commandBuffer = this.host.polydium$currentCommandBuffer();
        CheckpointExtension.CheckpointStorage checkpointStorage = this.host.polydium$checkpointStorage();
        VulkanDevice device = this.host.polydium$device();
        Supplier<String> previousLabel = this.suspendedPass.getLabel();
        VulkanDebug debug = device.instance().debug();
        debug.endDebugGroup(commandBuffer);
        checkpointStorage.recordCheckpoint(commandBuffer, CheckpointExtension.CheckpointType.END_RENDER_PASS, previousLabel);
        debug.beginDebugGroup(commandBuffer, descriptor.label());
        checkpointStorage.recordCheckpoint(commandBuffer, CheckpointExtension.CheckpointType.BEGIN_RENDER_PASS, descriptor.label());
        this.suspendedPass = null;
        this.suspendedDescriptor = null;
        this.openDescriptor = descriptor;
        this.openPassContinued = true;
        this.openPassSampledAttachment = false;
        //? if >= 26.4 {
        VulkanRenderPass pass = new VulkanRenderPass(device, (VulkanCommandEncoder) (Object) this.host, commandBuffer, checkpointStorage, area(descriptor), outputWidth(descriptor), outputHeight(descriptor), descriptor.label());
        //?} else {
        /*VulkanRenderPass pass = new VulkanRenderPass(device, (VulkanCommandEncoder) (Object) this.host, commandBuffer, checkpointStorage, area(descriptor), outputWidth(descriptor), outputHeight(descriptor), descriptor.depthAttachment() != null, descriptor.label());
        *///?}
        this.host.polydium$setCurrentRenderPass(pass);
        if (GpuProfileFlag.ENABLED && GpuProfiler.recording) {
            GpuProfiler.passContinued();
        }
        if (depthClear.isPresent()) {
            clearDepthInPass(commandBuffer, area(descriptor), (float) depthClear.getAsDouble(), depthView.texture());
        }
        return pass;
    }

    public void rememberDescriptor(RenderPassDescriptor descriptor) {
        //? if >= 26.4 {
        this.openDescriptor = descriptor.layout().subpasses().size() == 1 ? descriptor : null;
        //?} else {
        /*this.openDescriptor = descriptor;
        *///?}
        this.openPassContinued = false;
        this.openPassSampledAttachment = false;
        if (RenderPassStats.ENABLED) {
            RenderPassStats.begun();
        }
    }

    public void submitted() {
        if (RenderPassStats.ENABLED) {
            RenderPassStats.submit();
        }
    }

    public boolean suspendPass() {
        VulkanRenderPass current = this.host.polydium$currentRenderPass();
        if (current == null || this.openDescriptor == null || this.endingSuspendedPass) {
            return false;
        }
        if (this.openPassSampledAttachment) {
            this.openDescriptor = null;
            return false;
        }
        if (this.suspendedPass != null) {
            throw new IllegalStateException("A render pass is already suspended");
        }
        this.suspendedPass = current;
        this.suspendedDescriptor = this.openDescriptor;
        this.openDescriptor = null;
        this.host.polydium$setCurrentRenderPass(null);
        return true;
    }

    public void sampled(GpuTextureView view) {
        RenderPassDescriptor descriptor = this.openDescriptor;
        if (descriptor == null) {
            return;
        }
        GpuTexture texture = view.texture();
        boolean pendingClear = this.clears.containsKey(texture);
        boolean attached = attaches(descriptor, texture);
        int current = this.layouts.getInt(texture);
        boolean readable = current == VK10.VK_IMAGE_LAYOUT_GENERAL || !attached && readOnly(current);
        if (attached && !pendingClear) {
            this.openPassSampledAttachment = true;
        }
        if (pendingClear || !readable || attached && this.openPassContinued) {
            this.openPassContinued = false;
            this.restartPass(descriptor, texture, attached, attached && !pendingClear);
        }
    }

    public void beginUpload(GpuBufferSlice destination, ByteBuffer data) {
        this.deferDepth++;
        long buffer = ((VulkanGpuBuffer) destination.buffer()).vkBuffer();
        long start = destination.offset();
        long end = start + data.remaining();
        if (this.overlapsPending(buffer, start, end)) {
            this.flushBarrier();
        }
        this.uploadBuffer = buffer;
        this.uploadStart = start;
        this.uploadEnd = end;
        this.readBuffer = 0L;
    }

    public void beginCopy(GpuBufferSlice source, GpuBufferSlice target) {
        this.deferDepth++;
        long sourceBuffer = ((VulkanGpuBuffer) source.buffer()).vkBuffer();
        long targetBuffer = ((VulkanGpuBuffer) target.buffer()).vkBuffer();
        long sourceStart = source.offset();
        long sourceEnd = sourceStart + source.length();
        long targetStart = target.offset();
        long targetEnd = targetStart + source.length();
        if (this.overlapsPending(sourceBuffer, sourceStart, sourceEnd) || this.overlapsPending(targetBuffer, targetStart, targetEnd)) {
            this.flushBarrier();
        }
        this.uploadBuffer = targetBuffer;
        this.uploadStart = targetStart;
        this.uploadEnd = targetEnd;
        this.readBuffer = sourceBuffer;
        this.readStart = sourceStart;
        this.readEnd = sourceEnd;
    }

    public void beginTimestamp() {
        this.deferDepth++;
    }

    public void endDeferred() {
        this.deferDepth--;
    }

    public void deferUploadBarrier() {
        this.pendingRanges.add(this.uploadBuffer, this.uploadStart, this.uploadEnd, this.readBuffer, this.readStart, this.readEnd);
        this.barrierPending = true;
    }

    private boolean canContinue(RenderPassDescriptor descriptor) {
        RenderPassDescriptor previous = this.suspendedDescriptor;
        if (this.suspendedPass == null || this.barrierPending) {
            return false;
        }
        boolean depthClearElsewhere = true;
        if (!this.clears.isEmpty()) {
            for (var entry : this.clears.reference2ObjectEntrySet()) {
                if (persistLayouts() && !attaches(descriptor, entry.getKey())) {
                    continue;
                }
                if (entry.getValue().color() != null) {
                    return false;
                }
                depthClearElsewhere = false;
            }
        }
        //? if >= 26.4 {
        if (!area(descriptor).equals(area(previous)) || descriptor.layout().subpasses().size() != 1 || !descriptor.layout().equals(previous.layout())) {
            return false;
        }
        int depthIndex = descriptor.layout().subpass(0).depthStencilAttachment();
        for (int index = 0; index < descriptor.attachments().size(); index++) {
            RenderPassDescriptor.Attachment attachment = descriptor.attachments().get(index);
            RenderPassDescriptor.Attachment previousAttachment = previous.attachments().get(index);
            if (attachment.textureView() != previousAttachment.textureView() || !previousAttachment.store()) {
                return false;
            }
            if (attachment.clearValue() != null && (index != depthIndex || hasStencil(attachment.textureView().texture()))) {
                return false;
            }
        }
        RenderPassDescriptor.Attachment depth = depthAttachment(descriptor);
        if (depth == null) {
            return depthClearElsewhere;
        }
        return depthClearElsewhere || this.clears.containsKey(depth.textureView().texture()) && coversTexture(depth.textureView(), depth.textureView().texture(), area(descriptor));
        //?} else {
        /*if (!area(descriptor).equals(area(previous)) || descriptor.colorAttachments().size() != previous.colorAttachments().size()) {
            return false;
        }
        for (int index = 0; index < descriptor.colorAttachments().size(); index++) {
            RenderPassDescriptor.Attachment<Optional<Vector4fc>> color = descriptor.colorAttachments().get(index);
            RenderPassDescriptor.Attachment<Optional<Vector4fc>> previousColor = previous.colorAttachments().get(index);
            if (color == null || previousColor == null) {
                if (color != previousColor) {
                    return false;
                }
                continue;
            }
            if (color.textureView() != previousColor.textureView() || color.clearValue().isPresent()) {
                return false;
            }
        }
        RenderPassDescriptor.Attachment<OptionalDouble> depth = descriptor.depthAttachment();
        RenderPassDescriptor.Attachment<OptionalDouble> previousDepth = previous.depthAttachment();
        if (depth == null || previousDepth == null) {
            return depth == previousDepth && depthClearElsewhere;
        }
        if (depth.textureView() != previousDepth.textureView()) {
            return false;
        }
        return depthClearElsewhere || this.clears.containsKey(depth.textureView().texture()) && coversTexture(depth.textureView(), depth.textureView().texture(), area(descriptor));
        *///?}
    }

    private static void clearDepthInPass(VkCommandBuffer commandBuffer, RenderArea area, float depth, GpuTexture texture) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkClearRect.Buffer rects = VkClearRect.calloc(1, stack);
            rects.baseArrayLayer(0);
            rects.layerCount(1);
            rects.rect().offset().set(area.x(), area.y());
            rects.rect().extent().set(area.width(), area.height());
            VkClearAttachment.Buffer attachments = VkClearAttachment.calloc(1, stack);
            attachments.aspectMask(VK10.VK_IMAGE_ASPECT_DEPTH_BIT);
            attachments.clearValue().depthStencil().depth(depth);
            if (GpuProfileFlag.ENABLED)
                GpuProfiler.beginFlush(commandBuffer, clearLabel(null, texture));
            VK10.vkCmdClearAttachments(commandBuffer, attachments, rects);
            if (GpuProfileFlag.ENABLED)
                GpuProfiler.endFlush(commandBuffer);
        }
    }

    private void restartPass(RenderPassDescriptor descriptor, GpuTexture sampled, boolean attached, boolean pinGeneral) {
        if (RenderPassStats.ENABLED) {
            RenderPassStats.split(this.host.polydium$currentRenderPass().getLabel());
        }
        VkCommandBuffer commandBuffer = this.host.polydium$currentCommandBuffer();
        RenderArea area = area(descriptor);
        //? if >= 26.4 {
        List<RenderPassDescriptor.Attachment> attachments = new ArrayList<>(descriptor.attachments().size());
        for (RenderPassDescriptor.Attachment attachment : descriptor.attachments()) {
            attachments.add(new RenderPassDescriptor.Attachment(attachment.textureView(), true, attachment.store(), null));
        }
        RenderPassDescriptor loaded = new RenderPassDescriptor(descriptor.label(), descriptor.layout(), attachments, area);
        //?} else {
        /*RenderPassDescriptor.Attachment<OptionalDouble> depth = descriptor.depthAttachment();
        if (depth != null) {
            depth = new RenderPassDescriptor.Attachment<>(depth.textureView(), OptionalDouble.empty());
        }
        List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> colors = new ArrayList<>(descriptor.colorAttachments());
        for (int index = 0; index < colors.size(); index++) {
            RenderPassDescriptor.Attachment<Optional<Vector4fc>> color = colors.get(index);
            if (color != null && color.clearValue().isPresent()) {
                colors.set(index, new RenderPassDescriptor.Attachment<>(color.textureView(), Optional.empty()));
            }
        }
        RenderPassDescriptor loaded = replaced(descriptor, colors, depth, area);
        *///?}
        this.endRendering(commandBuffer);
        this.touched(sampled);
        int current = this.layouts.getInt(sampled);
        int target = attached || !this.host.polydium$readOnlySampling() ? VK10.VK_IMAGE_LAYOUT_GENERAL : readOnlyLayout(sampled);
        if (current == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            target = current;
        } else if (target == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            this.layouts.removeInt(sampled);
        } else {
            this.layouts.put(sampled, target);
        }
        if (pinGeneral && persistLayouts()) {
            this.layouts.put(sampled, VK10.VK_IMAGE_LAYOUT_GENERAL);
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            if (current == target) {
                memoryBarrier(commandBuffer, stack);
            } else {
                restartBarrier(commandBuffer, stack, sampled, current, target);
            }
            VkRect2D renderArea = VkRect2D.calloc(stack);
            renderArea.offset().set(area.x(), area.y());
            renderArea.extent().set(area.width(), area.height());
            //? if >= 26.4 {
            this.beginLoadedPass(stack, commandBuffer, loaded, renderArea);
            //?} else {
            /*if (this.host.polydium$dynamicRendering()) {
                this.beginLoadedRendering(stack, commandBuffer, loaded, renderArea);
            } else {
                this.host.polydium$beginLegacyRenderPass(stack, loaded, renderArea);
            }
            *///?}
        }
    }

    //? if >= 26.4 {
    private void beginLoadedPass(MemoryStack stack, VkCommandBuffer commandBuffer, RenderPassDescriptor descriptor, VkRect2D renderArea) {
        VulkanDevice device = this.host.polydium$device();
        List<RenderPassDescriptor.Attachment> attachments = descriptor.attachments();
        LongBuffer views = stack.mallocLong(attachments.size());
        for (int index = 0; index < attachments.size(); index++) {
            views.put(index, ((VulkanGpuTextureView) attachments.get(index).textureView()).vkImageView());
        }
        long renderPass = device.renderpassCache().getRenderPass(descriptor.layout(), attachments);
        VkFramebufferCreateInfo framebufferInfo = VkFramebufferCreateInfo.calloc(stack).sType$Default()
            .renderPass(renderPass)
            .pAttachments(views)
            .width(outputWidth(descriptor))
            .height(outputHeight(descriptor))
            .layers(1);
        LongBuffer pointer = stack.mallocLong(1);
        VulkanUtils.crashIfFailure(device, VK12.vkCreateFramebuffer(device.vkDevice(), framebufferInfo, null, pointer), "Failed to create VkFramebuffer");
        long framebuffer = pointer.get(0);
        ((VulkanCommandEncoder) (Object) this.host).queueForDestroy(() -> VK12.vkDestroyFramebuffer(device.vkDevice(), framebuffer, null));
        VkRenderPassBeginInfo beginInfo = VkRenderPassBeginInfo.calloc(stack).sType$Default()
            .renderPass(renderPass)
            .framebuffer(framebuffer)
            .renderArea(renderArea);
        VK12.vkCmdBeginRenderPass2(commandBuffer, beginInfo, VkSubpassBeginInfo.calloc(stack).sType$Default().contents(VK12.VK_SUBPASS_CONTENTS_INLINE));
    }
    //?} else {

    /*private void beginLoadedRendering(MemoryStack stack, VkCommandBuffer commandBuffer, RenderPassDescriptor descriptor, VkRect2D renderArea) {
        List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> colors = descriptor.colorAttachments();
        VkRenderingAttachmentInfo.Buffer colorInfos = VkRenderingAttachmentInfo.calloc(colors.size(), stack);
        for (int index = 0; index < colors.size(); index++) {
            RenderPassDescriptor.Attachment<Optional<Vector4fc>> color = colors.get(index);
            VkRenderingAttachmentInfo info = colorInfos.get(index).sType$Default();
            if (color == null) {
                info.imageLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED).loadOp(VK10.VK_ATTACHMENT_LOAD_OP_DONT_CARE).storeOp(VK10.VK_ATTACHMENT_STORE_OP_DONT_CARE);
            } else {
                this.loadAttachment(info, color.textureView());
            }
        }
        VkRenderingInfo renderingInfo = VkRenderingInfo.calloc(stack).sType$Default().renderArea(renderArea).layerCount(1).viewMask(0).pColorAttachments(colorInfos);
        if (descriptor.depthAttachment() != null) {
            renderingInfo.pDepthAttachment(this.loadAttachment(VkRenderingAttachmentInfo.calloc(stack).sType$Default(), descriptor.depthAttachment().textureView()));
        }
        KHRDynamicRendering.vkCmdBeginRenderingKHR(commandBuffer, renderingInfo);
    }

    private VkRenderingAttachmentInfo loadAttachment(VkRenderingAttachmentInfo info, GpuTextureView view) {
        return info.imageView(((VulkanGpuTextureView) view).vkImageView())
            .imageLayout(this.layouts.getInt(view.texture()))
            .loadOp(VK10.VK_ATTACHMENT_LOAD_OP_LOAD)
            .storeOp(VK10.VK_ATTACHMENT_STORE_OP_STORE);
    }
    *///?}

    private void endRendering(VkCommandBuffer commandBuffer) {
        //? if >= 26.4 {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VK12.vkCmdEndRenderPass2(commandBuffer, VkSubpassEndInfo.calloc(stack).sType$Default());
        }
        //?} else if >= 26.2 {
        /*VulkanLegacyRendering.endRendering(this.host.polydium$device(), commandBuffer);
        *///?} else {
        /*VulkanCommandEncoder.endRendering(this.host.polydium$device(), commandBuffer);
        *///?}
    }

    // Attachment-optimal layouts and held clears stay off NVIDIA, which keeps every image in GENERAL.
    private static boolean persistLayouts() {
        //? if >= 26.4 {
        return false;
        //?} else {
        /*if (nvidia == 0) {
            String vendor = RawGl.vendor();
            if (vendor == null) {
                return false;
            }
            nvidia = vendor.toLowerCase(Locale.ROOT).contains("nvidia") ? 1 : -1;
        }
        return nvidia < 0;
        *///?}
    }

    //? if < 26.4 {
    /*public void beginRendering(VkCommandBuffer commandBuffer, VkRenderingInfo renderingInfo, RenderPassDescriptor descriptor) {
        if (!persistLayouts()) {
            return;
        }
        List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> colors = descriptor.colorAttachments();
        RenderPassDescriptor.Attachment<OptionalDouble> depth = descriptor.depthAttachment();
        RenderArea area = area(descriptor);
        VkRenderingAttachmentInfo.Buffer colorInfos = renderingInfo.pColorAttachments();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageMemoryBarrier2.Buffer barriers = VkImageMemoryBarrier2.calloc(colors.size() + 1, stack);
            for (int index = 0; index < colors.size() && colorInfos != null; index++) {
                RenderPassDescriptor.Attachment<Optional<Vector4fc>> color = colors.get(index);
                if (color != null) {
                    this.attach(barriers, colorInfos.get(index), color.textureView(), area, VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
                }
            }
            VkRenderingAttachmentInfo depthInfo = renderingInfo.pDepthAttachment();
            if (depth != null && depthInfo != null) {
                this.attach(barriers, depthInfo, depth.textureView(), area, VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL);
            }
            if (barriers.flip().hasRemaining()) {
                VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).sType$Default().pImageMemoryBarriers(barriers));
            }
        }
    }

    private void attach(VkImageMemoryBarrier2.Buffer barriers, VkRenderingAttachmentInfo info, GpuTextureView view, RenderArea area, int layout) {
        GpuTexture texture = view.texture();
        int current = this.layouts.getInt(texture);
        if (current == VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL || readOnly(current)) {
            boolean discard = info.loadOp() == VK10.VK_ATTACHMENT_LOAD_OP_CLEAR && texture.getDepthOrLayers() == 1 && coversTexture(view, texture, area) && !hasStencil(texture);
            this.layouts.put(texture, layout);
            layoutBarrier(barriers.get(), texture, current, discard, layout);
        } else if (current == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            if (this.layouts.containsKey(texture) || info.loadOp() != VK10.VK_ATTACHMENT_LOAD_OP_CLEAR || texture.getDepthOrLayers() != 1 || !coversTexture(view, texture, area) || hasStencil(texture)) {
                return;
            }
            this.layouts.keySet().removeIf(tracked -> !this.clears.containsKey(tracked) && released(tracked));
            this.layouts.put(texture, layout);
            layoutBarrier(barriers.get(), texture, current, true, layout);
        }
        info.imageLayout(layout);
    }
    *///?}

    public void toGeneral(GpuTexture texture, boolean discard) {
        this.touched(texture);
        int current = this.layouts.getInt(texture);
        if (current == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            return;
        }
        this.layouts.removeInt(texture);
        transition(this.host.polydium$commandBuffer(), texture, current, discard && !hasStencil(texture), VK10.VK_IMAGE_LAYOUT_GENERAL);
    }

    public int toTransferSource(GpuTexture texture) {
        this.touched(texture);
        int current = this.layouts.getInt(texture);
        if (current == VK10.VK_IMAGE_LAYOUT_GENERAL || current == VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL) {
            return current;
        }
        this.layouts.put(texture, VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL);
        transition(this.host.polydium$commandBuffer(), texture, current, false, VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL);
        return VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
    }

    public int sampledLayout(GpuTexture texture) {
        int current = this.layouts.getInt(texture);
        return readOnly(current) ? current : VK10.VK_IMAGE_LAYOUT_GENERAL;
    }

    public static int sampledLayout(VulkanCommandEncoder encoder, GpuTexture texture) {
        return (Object) encoder instanceof Host host ? host.polydium$sampledLayout(texture) : VK10.VK_IMAGE_LAYOUT_GENERAL;
    }

    private static boolean readOnly(int layout) {
        return layout == VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL || layout == VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL;
    }

    private static int readOnlyLayout(GpuTexture texture) {
        return texture.getFormat().hasColorAspect() ? VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL : VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL;
    }

    private static void transition(VkCommandBuffer commandBuffer, GpuTexture texture, int current, boolean discard, int newLayout) {
        boolean timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, GpuProfiler.OP_BARRIER);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageMemoryBarrier2.Buffer barriers = VkImageMemoryBarrier2.calloc(1, stack);
            layoutBarrier(barriers.get(0), texture, current, discard, newLayout);
            VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).sType$Default().pImageMemoryBarriers(barriers));
        }
        if (timed)
            GpuProfiler.endFlush(commandBuffer);
    }

    private static void memoryBarrier(VkCommandBuffer commandBuffer, MemoryStack stack) {
        boolean timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, GpuProfiler.OP_BARRIER);
        VulkanCommandEncoder.memoryBarrier(commandBuffer, stack);
        if (timed)
            GpuProfiler.endFlush(commandBuffer);
    }

    // One dependency for both: the loaded attachments need the memory barrier, the sampled texture the transition.
    private static void restartBarrier(VkCommandBuffer commandBuffer, MemoryStack stack, GpuTexture sampled, int current, int target) {
        boolean timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, GpuProfiler.OP_BARRIER);
        VkImageMemoryBarrier2.Buffer images = VkImageMemoryBarrier2.calloc(1, stack);
        layoutBarrier(images.get(0), sampled, current, false, target);
        VkMemoryBarrier2.Buffer memory = VkMemoryBarrier2.calloc(1, stack);
        attachmentWrites(memory.get(0));
        VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).sType$Default().pMemoryBarriers(memory).pImageMemoryBarriers(images));
        if (timed)
            GpuProfiler.endFlush(commandBuffer);
    }

    /**
     * Makes a finished pass's attachment writes visible to every later use. Nothing else is written inside a pass: there
     * are no storage resources, and copies carry their own barrier. The source stages also wait for the pass's
     * vertex and fragment reads, so a later upload cannot overtake them.
     */
    public static void passEndBarrier(VkCommandBuffer commandBuffer, MemoryStack stack) {
        if (!persistLayouts()) {
            memoryBarrier(commandBuffer, stack);
            return;
        }
        boolean timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, GpuProfiler.OP_BARRIER);
        VkMemoryBarrier2.Buffer memory = VkMemoryBarrier2.calloc(1, stack);
        attachmentWrites(memory.get(0));
        VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).sType$Default().pMemoryBarriers(memory));
        if (timed)
            GpuProfiler.endFlush(commandBuffer);
    }

    private static void attachmentWrites(VkMemoryBarrier2 barrier) {
        barrier.sType$Default()
            .srcStageMask(COLOR_STAGE | DEPTH_STAGES)
            .srcAccessMask(KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT_KHR | KHRSynchronization2.VK_ACCESS_2_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT_KHR)
            .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR)
            .dstAccessMask(COLOR_ACCESS | DEPTH_ACCESS | KHRSynchronization2.VK_ACCESS_2_SHADER_READ_BIT_KHR
                | KHRSynchronization2.VK_ACCESS_2_TRANSFER_READ_BIT_KHR | KHRSynchronization2.VK_ACCESS_2_TRANSFER_WRITE_BIT_KHR);
    }

    private static long stages(int layout) {
        return switch (layout) {
            case VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL -> COLOR_STAGE;
            case VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL -> DEPTH_STAGES;
            case VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL ->
                KHRSynchronization2.VK_PIPELINE_STAGE_2_VERTEX_SHADER_BIT_KHR | KHRSynchronization2.VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT_KHR;
            case VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL -> KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT_KHR;
            default -> KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR;
        };
    }

    private static long access(int layout) {
        return switch (layout) {
            case VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL -> COLOR_ACCESS;
            case VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL -> DEPTH_ACCESS;
            case VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL ->
                KHRSynchronization2.VK_ACCESS_2_SHADER_READ_BIT_KHR;
            case VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL -> KHRSynchronization2.VK_ACCESS_2_TRANSFER_READ_BIT_KHR;
            default -> KHRSynchronization2.VK_ACCESS_2_MEMORY_READ_BIT_KHR | KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR;
        };
    }

    // An image in an optimal layout only allows that layout's accesses, so they are all a transition has to wait for.
    private static void layoutBarrier(VkImageMemoryBarrier2 barrier, GpuTexture texture, int current, boolean discard, int newLayout) {
        // Cached descriptors compare view and sampler only, and the layout is part of what was written.
        if (readOnly(current) || readOnly(newLayout)) {
            VulkanDynamicState.forgetDescriptors();
        }
        int aspect = texture.getFormat().hasColorAspect()
            ? VK10.VK_IMAGE_ASPECT_COLOR_BIT
            : VK10.VK_IMAGE_ASPECT_DEPTH_BIT | (hasStencil(texture) ? VK10.VK_IMAGE_ASPECT_STENCIL_BIT : 0);
        barrier.sType$Default()
            .srcStageMask(stages(current))
            .srcAccessMask(access(current))
            .dstStageMask(stages(newLayout))
            .dstAccessMask(access(newLayout))
            .oldLayout(discard ? VK10.VK_IMAGE_LAYOUT_UNDEFINED : current)
            .newLayout(newLayout)
            .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
            .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
            .image(((VulkanGpuTexture) texture).vkImage());
        barrier.subresourceRange().aspectMask(aspect).baseMipLevel(0).levelCount(texture.getMipLevels()).baseArrayLayer(0).layerCount(texture.getDepthOrLayers());
    }

    private static boolean released(GpuTexture texture) {
        //? if >= 26.2 {
        return texture.isClosed() && ((MixinVulkanTextureViewsAccessor) texture).polydium$views() == 0;
        //?} else {
        /*return texture.isClosed() && ((VulkanGpuTexture) texture).views() == 0;
        *///?}
    }

    private static int clearLabel(GpuTexture color, GpuTexture depth) {
        if (!GpuProfiler.recording) {
            return GpuProfiler.OP_CLEAR;
        }
        String name = color == null ? "" : " " + color.getLabel();
        if (depth != null) {
            name += " " + depth.getLabel() + (color == null ? "" : " (depth)");
        }
        return GpuProfiler.label("clear" + name);
    }

    private static boolean hasStencil(GpuTexture texture) {
        //? if >= 26.2 {
        return texture.getFormat().hasStencilAspect();
        //?} else {
        /*return false;
        *///?}
    }

    private void endSuspendedPass() {
        VulkanRenderPass pass = this.suspendedPass;
        if (pass == null) {
            return;
        }
        if (RenderPassStats.ENABLED) {
            RenderPassStats.split(pass.getLabel());
        }
        this.suspendedPass = null;
        this.suspendedDescriptor = null;
        VulkanRenderPass open = this.host.polydium$currentRenderPass();
        this.host.polydium$setCurrentRenderPass(pass);
        this.endingSuspendedPass = true;
        try {
            this.host.polydium$submitRenderPass();
        } finally {
            this.endingSuspendedPass = false;
            this.host.polydium$setCurrentRenderPass(open);
        }
    }

    private void flushClears() {
        this.flushClears(texture -> true);
    }

    private void flushClears(Predicate<GpuTexture> which) {
        if (this.clears.isEmpty()) {
            return;
        }
        // Taken out of the map before clearing: the host clear calls back into touched() and flushBeforeCommand().
        List<GpuTexture> textures = new ArrayList<>();
        List<Clear> values = new ArrayList<>();
        for (var iterator = this.clears.reference2ObjectEntrySet().fastIterator(); iterator.hasNext(); ) {
            var entry = iterator.next();
            if (which.test(entry.getKey())) {
                textures.add(entry.getKey());
                values.add(entry.getValue());
                iterator.remove();
            }
        }
        if (textures.isEmpty()) {
            return;
        }
        this.endSuspendedPass();
        VkCommandBuffer commandBuffer = this.host.polydium$currentCommandBuffer();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            for (int index = 0; index < textures.size(); index++) {
                GpuTexture texture = textures.get(index);
                Clear clear = values.get(index);
                if (released(texture)) {
                    continue;
                }
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.beginFlush(commandBuffer, clear.color() != null ? clearLabel(texture, null) : clearLabel(null, texture));
                if (clear.color() != null) {
                    this.host.polydium$clearColorUnsynced(stack, texture, clear.color());
                } else {
                    this.host.polydium$clearDepthUnsynced(stack, texture, clear.depth());
                }
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.endFlush(commandBuffer);
            }
            this.host.polydium$memoryBarrier(stack);
        }
    }

    private void flushBarrier() {
        this.endSuspendedPass();
        if (!this.barrierPending) {
            return;
        }
        VkCommandBuffer commandBuffer = this.host.polydium$currentCommandBuffer();
        if (commandBuffer == null) {
            throw new IllegalStateException("Upload barrier pending without a recording command buffer");
        }
        this.barrierPending = false;
        this.pendingRanges.clear();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            memoryBarrier(commandBuffer, stack);
        }
    }

    private boolean overlapsPending(long buffer, long start, long end) {
        return this.pendingRanges.overlaps(buffer, start, end);
    }

    private static RenderArea area(RenderPassDescriptor descriptor) {
        //? if >= 26.3 {
        return descriptor.renderArea();
        //?} else {
        /*return descriptor.renderArea;
        *///?}
    }

    //? if >= 26.4 {
    public static int outputWidth(RenderPassDescriptor descriptor) {
        return descriptor.attachments().getFirst().textureView().getWidth(0);
    }

    public static int outputHeight(RenderPassDescriptor descriptor) {
        return descriptor.attachments().getFirst().textureView().getHeight(0);
    }

    private static boolean attaches(RenderPassDescriptor descriptor, GpuTexture texture) {
        if (texture == null) {
            return false;
        }
        for (RenderPassDescriptor.Attachment attachment : descriptor.attachments()) {
            if (attachment.textureView().texture() == texture) {
                return true;
            }
        }
        return false;
    }

    private static RenderPassDescriptor.Attachment depthAttachment(RenderPassDescriptor descriptor) {
        int index = descriptor.layout().subpass(0).depthStencilAttachment();
        return index < 0 ? null : descriptor.attachments().get(index);
    }
    //?} else {
    /*public static int outputWidth(RenderPassDescriptor descriptor) {
        int width = 0;
        for (RenderPassDescriptor.Attachment<Optional<Vector4fc>> color : descriptor.colorAttachments()) {
            if (color != null) {
                width = color.textureView().getWidth(0);
            }
        }
        if (descriptor.colorAttachments().isEmpty() && descriptor.depthAttachment() != null) {
            width = descriptor.depthAttachment().textureView().getWidth(0);
        }
        return width;
    }

    public static int outputHeight(RenderPassDescriptor descriptor) {
        int height = 0;
        for (RenderPassDescriptor.Attachment<Optional<Vector4fc>> color : descriptor.colorAttachments()) {
            if (color != null) {
                height = color.textureView().getHeight(0);
            }
        }
        if (descriptor.colorAttachments().isEmpty() && descriptor.depthAttachment() != null) {
            height = descriptor.depthAttachment().textureView().getHeight(0);
        }
        return height;
    }

    private static boolean attaches(RenderPassDescriptor descriptor, GpuTexture texture) {
        if (texture == null) {
            return false;
        }
        for (RenderPassDescriptor.Attachment<Optional<Vector4fc>> color : descriptor.colorAttachments()) {
            if (color != null && color.textureView().texture() == texture) {
                return true;
            }
        }
        return descriptor.depthAttachment() != null && descriptor.depthAttachment().textureView().texture() == texture;
    }
    *///?}

    private static boolean coversTexture(GpuTextureView view, GpuTexture texture, RenderArea area) {
        return view.texture() == texture && texture.getMipLevels() == 1 && view.baseMipLevel() == 0 && view.mipLevels() == 1 && area.fillsTexture(view);
    }
}
//?}
