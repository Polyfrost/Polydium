package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if >= 26.1 {
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
//?} else
/*import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;*/
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = CreativeModeInventoryScreen.class, priority = 1100)
public abstract class MixinCreativeTabPageClamp {
    @WrapMethod(method = "getPage", remap = false)
    private int polydium$clampPage(CreativeModeTab tab, Operation<Integer> original) {
        //? if >= 26.1 {
        int pages = ((FabricCreativeModeInventoryScreen) this).getPageCount();
        //?} else
        /*int pages = ((FabricCreativeInventoryScreen) this).getPageCount();*/
        return Math.max(0, Math.min(original.call(tab), pages - 1));
    }
}
