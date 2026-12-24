package org.polyfrost.polydium.client

import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector
//? if >= 1.21.11
import org.polyfrost.polydium.compat.CwbBorderlessPresent

object PolydiumConfig : Config("polydium.json", "/assets/polydium/polydium_dark.svg", "Polydium", Category.PERFORMANCE) {
    //? if >= 1.21.11 {
    init {
        addCallback("captureFriendlyBorderless", Runnable { CwbBorderlessPresent.invalidateSurface() })
    }
    //?}

    override fun makeTree(): Tree = Tree.tree(id).also { OneConfigCollector().handle(it, PolydiumToggles(), 0) }
}
