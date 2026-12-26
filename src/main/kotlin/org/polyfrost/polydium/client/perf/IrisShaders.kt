package org.polyfrost.polydium.client.perf

import net.fabricmc.loader.api.FabricLoader
//? if iris
import net.irisshaders.iris.api.v0.IrisApi

object IrisShaders {
    private val IRIS = FabricLoader.getInstance().isModLoaded("iris")

    // A pack already records commands while its pipeline is built, before packInUse() reports it
    @JvmField var buildingPipeline = false

    @JvmStatic fun loaded(): Boolean = IRIS

    @JvmStatic fun packInUse(): Boolean = IRIS && Api.packInUse()

    @JvmStatic fun shadowPass(): Boolean = IRIS && Api.shadowPass()

    private object Api {
        @JvmStatic fun packInUse(): Boolean {
            //? if iris {
            return IrisApi.getInstance().isShaderPackInUse
            //?} else
            //return false;
        }

        @JvmStatic fun shadowPass(): Boolean {
            //? if iris {
            return IrisApi.getInstance().isRenderingShadowPass
            //?} else
            //return false;
        }
    }
}
