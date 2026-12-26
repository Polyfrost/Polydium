package org.polyfrost.polydium.client.perf

import net.minecraft.client.Minecraft

object InventoryClassPreload {
    private val CLASSES = listOf("net.minecraft.client.gui.ItemSlotMouseAction", "net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen", "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen", "net.minecraft.client.gui.screens.recipebook.RecipeBookComponent", "net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent", "net.minecraft.client.gui.screens.recipebook.RecipeBookComponent\$TabInfo", "net.minecraft.world.entity.player.StackedItemContents", "net.minecraft.world.entity.player.StackedContents", "net.minecraft.client.gui.screens.recipebook.SlotSelectTime", "net.minecraft.client.gui.screens.recipebook.GhostSlots", "net.minecraft.client.gui.screens.recipebook.RecipeBookPage", "net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent", "net.minecraft.client.gui.screens.recipebook.RecipeButton", "net.minecraft.client.gui.screens.inventory.EffectsInInventory", "net.minecraft.client.gui.BundleMouseActions", "net.minecraft.stats.RecipeBookSettings\$1", "net.minecraft.client.gui.screens.recipebook.GhostSlots\$GhostSlot", "net.minecraft.client.renderer.entity.state.ArmedEntityRenderState\$1", "net.minecraft.client.model.AnimationUtils", "net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRenderEvents", "net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRenderEvents\$AllowCapeRender")

    @JvmStatic fun start() {
        val loader = Minecraft::class.java.classLoader

        Thread.ofPlatform().daemon().name("Polydium Inventory Preload").start {
            for (name in CLASSES) {
                try {
                    Class.forName(name, false, loader)
                } catch (ignored: ClassNotFoundException) {
                    // the optional class isn't there, so its integration stays off
                }
            }
        }
    }
}
