package org.polyfrost.polydium.vulkan.compat;

//? if >= 26.1
import com.mojang.blaze3d.systems.CommandEncoderBackend;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Collection;

public interface GpuSurfaceBackend extends AutoCloseable {
    void configure(GpuSurface.Configuration config) throws SurfaceException;

    boolean isSuboptimal();

    void releaseSwapchain();

    void acquireNextTexture() throws SurfaceException;

    void blitFromTexture(CommandEncoderBackend commandEncoder, GpuTextureView textureView);

    void present();

    @Override
    void close();

    Collection<GpuSurface.PresentMode> supportedPresentModes();
}
