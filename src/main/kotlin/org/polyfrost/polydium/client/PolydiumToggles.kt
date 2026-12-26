package org.polyfrost.polydium.client

import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch

object PolydiumToggles {
    //? if >= 1.21.10
    @Switch(title = "polydium.config.deferredSky", description = "polydium.config.deferredSky.description")
    @JvmField var deferredSky = true

    //? if >= 1.21.8
    @Switch(title = "polydium.config.guiItemBake", description = "polydium.config.guiItemBake.description")
    @JvmField var guiItemBake = true

    //? if >= 1.21.8
    @Switch(title = "polydium.config.guiItemGlint", description = "polydium.config.guiItemGlint.description")
    @JvmField var guiItemGlint = true

    @Switch(title = "polydium.config.particleSectionCull", description = "polydium.config.particleSectionCull.description")
    @JvmField var particleSectionCull = true

    @Switch(title = "polydium.config.sectionCacheSize", description = "polydium.config.sectionCacheSize.description")
    @JvmField var sectionCacheSize = true

    //? if >= 1.21.10
    @Switch(title = "polydium.config.debugEntryCache", description = "polydium.config.debugEntryCache.description")
    @JvmField var debugEntryCache = true

    @Switch(title = "polydium.config.soundListenerThrottle", description = "polydium.config.soundListenerThrottle.description")
    @JvmField var soundListenerThrottle = true

    //? if < 26.1
    //@Switch(title = "polydium.config.preciseFrameLimiter", description = "polydium.config.preciseFrameLimiter.description")
    @JvmField var preciseFrameLimiter = true

    //? if >= 1.21.10
    @Switch(title = "polydium.config.hideLevelLoadingScreen", description = "polydium.config.hideLevelLoadingScreen.description")
    @JvmField var hideLevelLoadingScreen = true

    @Switch(title = "polydium.config.hideReloadOverlay")
    @JvmField var hideReloadOverlay = true

    @Switch(title = "polydium.config.hideTitleFade")
    @JvmField var hideTitleFade = true

    @Switch(title = "polydium.config.spriteMipRelease", description = "polydium.config.spriteMipRelease.description")
    @JvmField var spriteMipRelease = true

    @Switch(title = "polydium.config.textEffectMerge", description = "polydium.config.textEffectMerge.description")
    @JvmField var textEffectMerge = true

    //? if < 26.1
    //@Switch(title = "polydium.config.opaqueItemCutout", description = "polydium.config.opaqueItemCutout.description")
    @JvmField var opaqueItemCutout = false

    //? if < 1.21.4
    //@Switch(title = "polydium.config.singlePassTextShadow", description = "polydium.config.singlePassTextShadow.description")
    @JvmField var singlePassTextShadow = true

    //? if >= 26.3
    @Switch(title = "polydium.config.skyMainPass", description = "polydium.config.skyMainPass.description")
    @JvmField var skyMainPass = true

    //? if >= 1.21.11
    @Switch(title = "polydium.config.captureFriendlyBorderless", description = "polydium.config.captureFriendlyBorderless.description")
    @JvmField var captureFriendlyBorderless = false

    //? if >= 1.21.8
    @Switch(title = "polydium.config.occlusionCulling", description = "polydium.config.occlusionCulling.description")
    @JvmField var occlusionCulling = true

    @JvmField var skipItemQuadStack = true

    @Switch(title = "polydium.config.outlineScissor", description = "polydium.config.outlineScissor.description")
    @JvmField var outlineScissor = true

    @Switch(title = "polydium.config.idleBlockEntityTicks", description = "polydium.config.idleBlockEntityTicks.description")
    @JvmField var idleBlockEntityTicks = true

    //? if >= 1.21.11
    @Switch(title = "polydium.config.earlyAcquire", description = "polydium.config.earlyAcquire.description")
    @JvmField var earlyAcquire = true

    //? if >= 1.21.11 && < 26.2
    //@Slider(title = "polydium.config.framesInFlight", description = "polydium.config.framesInFlight.description", min = 2F, max = 4F, step = 1F)
    @JvmField var framesInFlight = 2

    @Switch(title = "polydium.config.dynamicLightOptimisticRead", description = "polydium.config.dynamicLightOptimisticRead.description")
    @JvmField var dynamicLightOptimisticRead = true

    @Switch(title = "polydium.config.clientLightBudget", description = "polydium.config.clientLightBudget.description")
    @JvmField var clientLightBudget = true

    @Switch(title = "polydium.config.chunkLoadDirtyOnce", description = "polydium.config.chunkLoadDirtyOnce.description")
    @JvmField var chunkLoadDirtyOnce = true

    @Switch(title = "polydium.config.particleLightCacheRead", description = "polydium.config.particleLightCacheRead.description")
    @JvmField var particleLightCacheRead = true

    //? if >= 1.21.10
    @Switch(title = "polydium.config.particleTickOverlap", description = "polydium.config.particleTickOverlap.description")
    @JvmField var particleTickOverlap = true

    //? if >= 1.21.10
    @Switch(title = "polydium.config.particleParallelExtract", description = "polydium.config.particleParallelExtract.description")
    @JvmField var particleParallelExtract = true

    @Switch(title = "polydium.config.modelFastChildren", description = "polydium.config.modelFastChildren.description")
    @JvmField var modelFastChildren = true

    //? if >= 26.2
    @Switch(title = "polydium.config.modelInstancing", description = "polydium.config.modelInstancing.description")
    @JvmField var modelInstancing = true

    @Switch(title = "polydium.config.syncedDataCopies", description = "polydium.config.syncedDataCopies.description")
    @JvmField var syncedDataCopies = true

    @Switch(title = "polydium.config.parallelBlockStateCache", description = "polydium.config.parallelBlockStateCache.description")
    @JvmField var parallelBlockStateCache = true

    @Switch(title = "polydium.config.initialScreensProfile", description = "polydium.config.initialScreensProfile.description")
    @JvmField var initialScreensProfile = true

    //? if >= 1.21.11
    @Switch(title = "polydium.config.animatedSpriteOrder", description = "polydium.config.animatedSpriteOrder.description")
    @JvmField var animatedSpriteOrder = true

    @Switch(title = "polydium.config.nearestPlaneQuadOrder", description = "polydium.config.nearestPlaneQuadOrder.description")
    @JvmField var nearestPlaneQuadOrder = true

    @Switch(title = "polydium.config.glIndirectTerrain", description = "polydium.config.glIndirectTerrain.description")
    @JvmField var glIndirectTerrain = true

    //? if >= 26.3
    @Switch(title = "polydium.config.glNvidiaBufferStorage", description = "polydium.config.glNvidiaBufferStorage.description")
    @JvmField var glNvidiaBufferStorage = false

    //? if >= 1.21.11
    @Switch(title = "polydium.config.glLazyFramebufferUnbind", description = "polydium.config.glLazyFramebufferUnbind.description")
    @JvmField var glLazyFramebufferUnbind = true

    //? if >= 26.2
    @Switch(title = "polydium.config.backgroundVertexCopy", description = "polydium.config.backgroundVertexCopy.description")
    @JvmField var backgroundVertexCopy = true

    @Switch(title = "polydium.config.xaeroMinimapHudCache", description = "polydium.config.xaeroMinimapHudCache.description")
    @JvmField var xaeroMinimapHudCache = true

    @Switch(title = "polydium.config.xaeroRadarIconCache", description = "polydium.config.xaeroRadarIconCache.description")
    @JvmField var xaeroRadarIconCache = true

    @Switch(title = "polydium.config.xaeroWorldMapRegionThrottle", description = "polydium.config.xaeroWorldMapRegionThrottle.description")
    @JvmField var xaeroWorldMapRegionThrottle = true
}
