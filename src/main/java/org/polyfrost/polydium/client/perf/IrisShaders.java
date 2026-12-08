package org.polyfrost.polydium.client.perf;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;

public final class IrisShaders {
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    private IrisShaders() {
    }

    public static boolean loaded() {
        return IRIS;
    }

    public static boolean packInUse() {
        return IRIS && Api.packInUse();
    }

    public static boolean shadowPass() {
        return IRIS && Api.shadowPass();
    }

    private static final class Api {
        private static final IrisApi VULKAN = vulkanPort();

        static boolean packInUse() {
            return IrisApi.getInstance().isShaderPackInUse() || VULKAN != null && VULKAN.isShaderPackInUse();
        }

        static boolean shadowPass() {
            return IrisApi.getInstance().isRenderingShadowPass() || VULKAN != null && VULKAN.isRenderingShadowPass();
        }

        // The nested Vulkan Iris port registers its own API instance; IrisApi.getInstance() stays on stock Iris.
        private static IrisApi vulkanPort() {
            if (!FabricLoader.getInstance().isModLoaded("polydium-iris-vulkan"))
                return null;
            try {
                return (IrisApi) Class.forName("org.polyfrost.polydium.iris.apiimpl.IrisApiV0Impl").getField("INSTANCE").get(null);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
    }
}
