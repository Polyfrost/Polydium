package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 1.21.8 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice.MappedView;
//?} else {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer.MappedView;
import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.polyfrost.polydium.vulkan.VulkanDevice;
*///?}
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.polyfrost.polydium.client.perf.PersistentRingBuffer;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(MappableRingBuffer.class)
public abstract class MixinMappableRingBufferPersistentMap implements PersistentRingBuffer {
    @Unique
    private static final boolean POLYDIUM$GL_NEEDS_FLUSH = PolydiumMixinPlugin.isDisabled("org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlBufferMapFlags");

    @Shadow
    @Final
    private GpuBuffer[] buffers;

    @Shadow
    private int current;

    @Unique
    private MappedView @Nullable [] polydium$views;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Override
    public @Nullable ByteBuffer polydium$persistentData(GpuBuffer buffer) {
        int index = this.current;
        if (this.buffers[index] != buffer) {
            return null;
        }
        MappedView[] views = this.polydium$views;
        if (views == null) {
            views = this.polydium$views = new MappedView[this.buffers.length];
        }
        MappedView view = views[index];
        if (view == null) {
            //? if >= 26.2 {
            if ((buffer.usage() & GpuBuffer.USAGE_MAP_WRITE) == 0 || buffer.size() > Integer.MAX_VALUE
                    || (buffer instanceof GlBuffer gl && (POLYDIUM$GL_NEEDS_FLUSH || !gl.canPersistentMap))) {
                return null;
            }
            view = views[index] = buffer.map(false, true);
            //?} else {
            /*if ((buffer.usage() & GpuBuffer.USAGE_MAP_WRITE) == 0 || buffer.size() > Integer.MAX_VALUE
                || (buffer instanceof GlBuffer gl && (POLYDIUM$GL_NEEDS_FLUSH || gl.persistentBuffer == null))) {
                return null;
            }
            view = views[index] = RenderSystem.getDevice().createCommandEncoder().mapBuffer(buffer, false, true);
            *///?}
        }
        return view.data();
    }

    @Override
    public void polydium$releasePersistentViews() {
        MappedView[] views = this.polydium$views;
        if (views == null) {
            return;
        }
        this.polydium$views = null;
        for (MappedView view : views) {
            if (view != null) {
                view.close();
            }
        }
    }

    //? if < 26.2 {
    /*@Inject(method = "rotate", at = @At("TAIL"))
    private void polydium$moveToSystemMemory(CallbackInfo ci) {
        GpuBuffer buffer = this.buffers[this.current];
        if (!VulkanActive.active || !VulkanDevice.current().belongsInSystemMemory(buffer.usage())) {
            return;
        }
        MappedView[] views = this.polydium$views;
        if (views != null && views[this.current] != null) {
            views[this.current].close();
            views[this.current] = null;
        }
        this.buffers[this.current] = RenderSystem.getDevice().createBuffer(() -> "Vertex ring in system memory", buffer.usage(), buffer.size());
        buffer.close();
    }
    *///?}

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$closePersistentViews(CallbackInfo ci) {
        this.polydium$releasePersistentViews();
    }
}
//?}
