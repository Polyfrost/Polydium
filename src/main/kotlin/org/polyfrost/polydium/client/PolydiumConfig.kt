package org.polyfrost.polydium.client

//? if >= 1.21.1 {
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector
//? if >= 1.21.11
import org.polyfrost.polydium.compat.CwbBorderlessPresent

object PolydiumConfig : Config("polydium.json", "Polydium", Category.PERFORMANCE) {
    //? if >= 1.21.11 {
    init {
        addCallback("captureFriendlyBorderless", Runnable { CwbBorderlessPresent.invalidateSurface() })
    }
    //?}

    override fun makeTree(): Tree = Tree.tree(id).also { OneConfigCollector().handle(it, PolydiumToggles(), 0) }
}
//?} else {
/*// No OneConfig v1 build exists for 1.20.1, so toggles stay at their defaults
object PolydiumConfig {
    fun preload() = Unit
}
*///?}
