package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.4 {
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @AllowInjector.VanillaAccessor(reason = "AbstractRecipeBookScreen overrides this protected method")
    @Invoker("getHoveredSlot")
    @Nullable
    SlotWidget polydium$getHoveredSlot();
}
//?}
