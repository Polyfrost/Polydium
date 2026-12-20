package org.polyfrost.polydium.client.perf;

import net.fabricmc.loader.api.FabricLoader;
//? if iris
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
        //? if iris
        private static final IrisApi VULKAN = vulkanPort();

        static boolean packInUse() {
            //? if iris {
            return IrisApi.getInstance().isShaderPackInUse() || VULKAN != null && VULKAN.isShaderPackInUse();
            //?} else
            //return false;
        }

        static boolean shadowPass() {
            //? if iris {
            return IrisApi.getInstance().isRenderingShadowPass() || VULKAN != null && VULKAN.isRenderingShadowPass();
            //?} else
            //return false;
        }

        //? if iris {
        private static IrisApi vulkanPort() {
            if (!FabricLoader.getInstance().isModLoaded("polydium-iris-vulkan"))
                return null;
            try {
                return (IrisApi) Class.forName("org.polyfrost.polydium.iris.apiimpl.IrisApiV0Impl").getField("INSTANCE").get(null);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
        //?}
    }
}
