package org.polyfrost.polydium.client.perf;

//? if >= 26.2 && < 26.4 {
/*import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jspecify.annotations.Nullable;

public interface ClearViewCache {
    @Nullable GpuTextureView polydium$clearView();

    void polydium$setClearView(GpuTextureView view);

    static @Nullable GpuTextureView find(GpuTexture texture, int baseMipLevel, int mipLevels) {
        if (texture.isClosed() || !(texture instanceof ClearViewCache cache)) {
            return null;
        }
        GpuTextureView view = cache.polydium$clearView();
        return view != null && view.baseMipLevel() == baseMipLevel && view.mipLevels() == mipLevels ? view : null;
    }

    static void store(GpuTexture texture, GpuTextureView view) {
        if (!texture.isClosed() && texture instanceof ClearViewCache cache) {
            cache.polydium$setClearView(view);
        }
    }

    static boolean isCached(GpuTextureView view) {
        return view.texture() instanceof ClearViewCache cache && cache.polydium$clearView() == view;
    }
}
*///?}
