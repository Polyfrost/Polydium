package org.polyfrost.polydium.mixin.client.fix;

import net.minecraft.client.Minecraft;
//? if >= 26.4
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >= 1.21.10
import net.minecraft.client.input.MouseButtonEvent;
//? if >= 26.1 {
import net.minecraft.world.inventory.ContainerInput;
//?} else
/*import net.minecraft.world.inventory.ClickType;*/
//? if < 26.4
/*import net.minecraft.world.inventory.Slot;*/
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(AbstractContainerScreen.class)
public abstract class MixinContainerMouseKeys {
    //? if >= 26.4 {
    @Shadow
    protected abstract SlotWidget getHoveredSlot();

    @Shadow
    protected abstract void slotClicked(SlotWidget slot, int slotId, int buttonNum, ContainerInput input);

    @AllowInjector.CancellableInject(reason = "Runs after vanilla's own mouse handling and before the slot click, so it must cancel there")
    @Inject(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;getHoveredSlot()Lnet/minecraft/client/gui/components/inventory/SlotWidget;"), cancellable = true)
    private void polydium$mouseBoundKeys(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.keyInventory.matchesMouse(event)) {
            ((Screen) (Object) this).onClose();
            cir.setReturnValue(true);
            return;
        }
        SlotWidget hovered = this.getHoveredSlot();
        if (hovered != null && hovered.slot().hasItem() && minecraft.options.keyDrop.matchesMouse(event)) {
            this.slotClicked(hovered, hovered.slot().index, event.hasControlDown() ? 1 : 0, ContainerInput.THROW);
            cir.setReturnValue(false);
        }
    }
    //?}

    //? if < 26.4 {
    /*@Shadow
    protected Slot hoveredSlot;
    *///?}

    //? if >= 26.1 && < 26.4 {
    /*@Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int buttonNum, ContainerInput input);
    *///?}

    //? if < 26.1 {
    /*@Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int buttonNum, ClickType input);
    *///?}

    //? if >= 1.21.10 && < 26.4 {
    /*@AllowInjector.CancellableInject(reason = "Runs after vanilla's own mouse handling and before the slot click, so it must cancel there")
    @Inject(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;getHoveredSlot(DD)Lnet/minecraft/world/inventory/Slot;"), cancellable = true)
    private void polydium$mouseBoundKeys(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.keyInventory.matchesMouse(event)) {
            ((Screen) (Object) this).onClose();
            cir.setReturnValue(true);
        } else if (this.hoveredSlot != null && this.hoveredSlot.hasItem() && minecraft.options.keyDrop.matchesMouse(event)) {
            //? if >= 26.1 {
            this.slotClicked(this.hoveredSlot, this.hoveredSlot.index, event.hasControlDown() ? 1 : 0, ContainerInput.THROW);
            //?} else
            /^this.slotClicked(this.hoveredSlot, this.hoveredSlot.index, event.hasControlDown() ? 1 : 0, ClickType.THROW);^/
            cir.setReturnValue(false);
        }
    }
    *///?}

    //? if < 1.21.10 {
    /*@AllowInjector.CancellableInject(reason = "Runs after vanilla's own mouse handling and before the slot click, so it must cancel there")
    @Inject(method = "mouseClicked", at = @At(value = "INVOKE", target = /^? if >= 1.21.4 {^/"Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;getHoveredSlot(DD)Lnet/minecraft/world/inventory/Slot;"/^?} else {^//^"Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;findSlot(DD)Lnet/minecraft/world/inventory/Slot;"^//^?}^/), cancellable = true)
    private void polydium$mouseBoundKeys(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.keyInventory.matchesMouse(button)) {
            ((Screen) (Object) this).onClose();
            cir.setReturnValue(true);
        } else if (this.hoveredSlot != null && this.hoveredSlot.hasItem() && minecraft.options.keyDrop.matchesMouse(button)) {
            this.slotClicked(this.hoveredSlot, this.hoveredSlot.index, Screen.hasControlDown() ? 1 : 0, ClickType.THROW);
            cir.setReturnValue(false);
        }
    }
    *///?}
}
