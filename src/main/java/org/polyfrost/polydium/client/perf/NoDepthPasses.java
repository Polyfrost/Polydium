package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 && < 26.4 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.PolydiumToggles;
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanActive;
*///?}
//? if < 26.1
/*import com.mojang.blaze3d.platform.DepthTestFunction;*/

public final class NoDepthPasses {
    //? if >= 26.3 {
    public static final String CREATE_RENDER_PASS = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/Optional;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/commands/RenderPass;";
    //?} else if >= 26.2 {
    /*public static final String CREATE_RENDER_PASS = "Lcom/mojang/blaze3d/systems/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/Optional;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;";
    *///?} else {
    /*public static final String CREATE_RENDER_PASS = "Lcom/mojang/blaze3d/systems/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;";
    *///?}

    private NoDepthPasses() {
    }

    public static boolean enabled() {
        if (!PolydiumToggles.skipUnusedGpuWork) {
            return false;
        }
        //? if >= 26.2 {
        return !"OpenGL".equals(RenderSystem.getDevice().getDeviceInfo().backendName());
        //?} else {
        /*return VulkanActive.active;
        *///?}
    }

    public static boolean usesDepth(RenderPipeline pipeline) {
        //? if >= 26.1 {
        return pipeline.wantsDepthTexture();
        //?} else {
        /*return pipeline.getDepthTestFunction() != DepthTestFunction.NO_DEPTH_TEST;
        *///?}
    }

    public static @Nullable GpuTextureView depth(@Nullable GpuTextureView depth, RenderPipeline pipeline) {
        return depth != null && enabled() && !usesDepth(pipeline) ? null : depth;
    }
}
//?}
