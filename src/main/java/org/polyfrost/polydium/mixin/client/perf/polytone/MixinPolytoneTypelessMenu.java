package org.polyfrost.polydium.mixin.client.perf.polytone;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
        "net.mehvahdjukaar.polytone.content.slotify.GuiModifierManager",
        "net.mehvahdjukaar.polytone.slotify.GuiModifierManager"
}, remap = false)
public abstract class MixinPolytoneTypelessMenu {
    @WrapOperation(
            method = {"getSlotModifiers", "getScreenModifier"},
            //? if >= 26.1 {
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;getType()Lnet/minecraft/world/inventory/MenuType;", remap = false),
            //?} else {
            /*at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1703;method_17358()Lnet/minecraft/class_3917;", remap = false),
            *///?}
            remap = false, require = 0)
    private @Nullable MenuType<?> polydium$skipTypelessMenu(AbstractContainerMenu menu, Operation<MenuType<?>> original) {
        Class<?> type = menu.getClass();
        if (type == InventoryMenu.class || type == CreativeModeInventoryScreen.ItemPickerMenu.class) {
            return null;
        }
        return original.call(menu);
    }
}
