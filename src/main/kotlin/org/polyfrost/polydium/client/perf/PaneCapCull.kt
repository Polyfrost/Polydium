//~ identifier
package org.polyfrost.polydium.client.perf

import org.polyfrost.polydium.client.minecraftOrNull

//? if >= 1.21.1 {
import net.minecraft.client.Minecraft
import net.minecraft.core.Direction
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManager
import org.slf4j.LoggerFactory

object PaneCapCull {
    private val TEMPLATES = arrayOf(
        "template_glass_pane_post", "template_glass_pane_side", "template_glass_pane_side_alt",
        "template_bars_cap", "template_bars_post_ends", "template_bars_side", "template_bars_side_alt",
        "iron_bars_cap", "iron_bars_post_ends", "iron_bars_side", "iron_bars_side_alt"
    )

    private var logged = false

    @JvmStatic fun capFace(fromX: Float, fromY: Float, fromZ: Float, toX: Float, toY: Float, toZ: Float, facing: Direction): Direction? {
        if (facing.axis != Direction.Axis.Y || fromX != 7.0F || toX != 9.0F || fromZ != 7.0F || toZ != 9.0F) {
            return null
        }
        if (fromY == 0.0F && toY == 16.0F) {
            return facing
        }
        if (fromY == toY) {
            if (facing == Direction.UP && fromY >= 15.99F) {
                return Direction.UP
            }
            if (facing == Direction.DOWN && fromY <= 0.01F) {
                return Direction.DOWN
            }
        }
        return null
    }

    @JvmStatic fun cullFace(fromX: Float, fromY: Float, fromZ: Float, toX: Float, toY: Float, toZ: Float, facing: Direction): Direction? {
        val cap = capFace(fromX, fromY, fromZ, toX, toY, toZ, facing)
        return if (cap != null && vanillaModels()) cap else null
    }

    @JvmStatic private fun vanillaModels(): Boolean {
        val minecraft = minecraftOrNull() ?: return false
        val resources = minecraft.resourceManager
        for (template in TEMPLATES) {
            val path = "models/block/$template.json"
            val pack = resources.getResource(Identifier.withDefaultNamespace(path))
                .map { resource -> resource.sourcePackId() }.orElse("vanilla")
            if ("vanilla" != pack) {
                return standDown("$path comes from pack $pack")
            }
        }
        return true
    }

    @JvmStatic private fun standDown(reason: String): Boolean {
        if (!logged) {
            logged = true
            LoggerFactory.getLogger("polydium/perf").debug("PaneCapCull stands down: {}", reason)
        }
        return false
    }
}
//?}
