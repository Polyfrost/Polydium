package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

//? if < 26.1
//import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
//? if >= 26.1
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import java.nio.ByteBuffer;
import java.util.List;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.polyfrost.polydium.vulkan.XaeroVulkan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = {
        "xaero.map.graphics.OpenGlHelper",
        "xaero.map.graphics.TextureUploader",
        "xaero.map.graphics.TextureUploadBenchmark",
        "xaero.map.graphics.GpuObjectDeleter",
        "xaero.map.MapLimiter",
        "xaero.map.file.export.PNGExporter",
        "xaero.map.region.MapTileChunk",
        "xaero.map.highlight.DimensionHighlighterHandler",
        "xaero.map.region.LeveledRegion",
        "xaero.map.region.texture.RegionTexture"
}, remap = false)
public class MixinVulkanXaeroWorldMap {

    @AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "copyTextureToBGRAPackBuffer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$download(GpuTexture texture, GpuBuffer packBuffer, long packBufferOffset, CallbackInfo ci) {
        if (!VulkanActive.active) return;
        XaeroVulkan.downloadToPackBuffer(texture, packBuffer, packBufferOffset);
        ci.cancel();
    }

    @WrapOperation(method = "uploadBufferHelper*", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;mapBuffer(Lcom/mojang/renderpearl/api/buffers/GpuBuffer;ZZ)Lcom/mojang/renderpearl/api/buffers/GpuBuffer$MappedView;"), require = 0)
    private GpuBuffer.MappedView polydium$awaitDownload(CommandEncoder encoder, GpuBuffer buffer, boolean read, boolean write, Operation<GpuBuffer.MappedView> original) {
        if (VulkanActive.active) XaeroVulkan.awaitDownload(buffer);
        return original.call(encoder, buffer, read, write);
    }

    //? if < 26.1 {
    /*@AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "downloadMapTextureToBGRABuffer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$downloadSync(GpuTexture texture, ByteBuffer out, CallbackInfo ci) {
        if (!VulkanActive.active) return;
        XaeroVulkan.downloadToBgra(texture, out);
        ci.cancel();
    }
    *///?}

    @AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "copyBGRAUnpackBufferToMapTexture", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$upload(GpuBuffer unpackBuffer, GpuTexture texture, int level, TextureFormat internalFormat, int width, int height, int border, long offset, CallbackInfo ci) {
        if (!VulkanActive.active) return;
        XaeroVulkan.copyBufferToTexture(unpackBuffer, texture, 0, 0, width, height);
        ci.cancel();
    }

    @AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "copyBGRAUnpackBufferToSubMapTexture", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$uploadSub(GpuBuffer unpackBuffer, GpuTexture texture, int level, int xOffset, int yOffset, int width, int height, long offset, CallbackInfo ci) {
        if (!VulkanActive.active) return;
        XaeroVulkan.copyBufferToTexture(unpackBuffer, texture, xOffset, yOffset, width, height);
        ci.cancel();
    }

    @AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "uploadBGRABufferToMapTexture", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$write(ByteBuffer colorBuffer, GpuTexture texture, TextureFormat internalFormat, int width, int height, CallbackInfo ci) {
        if (!VulkanActive.active) return;
        XaeroVulkan.writeToTexture(texture, colorBuffer, width, height);
        ci.cancel();
    }

    @WrapOperation(method = {"uploadTextures", "post"}, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glFinish()V"), require = 0)
    private void polydium$finish(Operation<Void> original) {
        if (VulkanActive.active) XaeroVulkan.finish();
        else original.call();
    }

    @AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "deleteBuffers(Ljava/util/List;I)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$deleteBuffers(List<GpuBuffer> buffers, int count, CallbackInfo ci) {
        if (!VulkanActive.active || buffers == null) return;
        for (int i = 0; i < count && !buffers.isEmpty(); i++) buffers.remove(buffers.size() - 1).close();
        ci.cancel();
    }

    //? if < 26.1 {
    /*@AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = {"unbindPackBuffer", "unbindUnpackBuffer"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$skipUnbind(CallbackInfo ci) {
        if (VulkanActive.active) ci.cancel();
    }
    *///?}

    //? if < 26.1 {
    /*@ModifyExpressionValue(method = "deleteTextures", at = @At(value = "INVOKE", target = "Lxaero/map/graphics/OpenGlHelper;isUsingOpenGL()Z"), require = 0)
    private static boolean polydium$deleteTexturesAnyBackend(boolean usingOpenGL) {
        return usingOpenGL || VulkanActive.active;
    }
    *///?}

    @AllowInjector.CancellableInject(reason = "Replaces Xaero's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "updateAvailableVRAM", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$skipVram(CallbackInfo ci) {
        if (VulkanActive.active) ci.cancel();
    }

    //? if >= 26.1 {
    @WrapOperation(method = "export", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/GpuFence;awaitCompletion(J)Z"), require = 0)
    private boolean polydium$submitThenAwait(GpuFence fence, long timeout, Operation<Boolean> original) {
        if (VulkanActive.active) XaeroVulkan.submit();
        return original.call(fence, timeout);
    }
    //?}

    @WrapOperation(method = {"putColour", "applyChunkHighlightColors"}, at = @At(value = "INVOKE", target = "Ljava/nio/ByteBuffer;putInt(II)Ljava/nio/ByteBuffer;"), require = 0)
    private ByteBuffer polydium$putColour(ByteBuffer buffer, int pos, int colour, Operation<ByteBuffer> original) {
        return VulkanActive.active ? XaeroVulkan.putColour(buffer, pos, colour) : original.call(buffer, pos, colour);
    }

    @WrapOperation(method = "applyChunkHighlightColors", at = @At(value = "INVOKE", target = "Ljava/nio/ByteBuffer;getInt(I)I"), require = 0)
    private int polydium$getColour(ByteBuffer buffer, int pos, Operation<Integer> original) {
        return VulkanActive.active ? XaeroVulkan.getColour(buffer, pos) : original.call(buffer, pos);
    }
}
