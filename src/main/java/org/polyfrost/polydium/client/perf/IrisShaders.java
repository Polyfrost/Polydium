package org.polyfrost.polydium.client.perf;

import net.fabricmc.loader.api.FabricLoader;
//? if iris
import net.irisshaders.iris.api.v0.IrisApi;

public final class IrisShaders {
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");
    // A pack already records commands while its pipeline is built, before packInUse() reports it
    public static boolean buildingPipeline;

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
        static boolean packInUse() {
            //? if iris {
            return IrisApi.getInstance().isShaderPackInUse();
            //?} else
            //return false;
        }

        static boolean shadowPass() {
            //? if iris {
            return IrisApi.getInstance().isRenderingShadowPass();
            //?} else
            //return false;
        }
    }
}
