package org.polyfrost.polydium.mixin.client.compat.tooltipscroll;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.polydium.compat.TooltipWheel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.provismet.tooltipscroll.ScrollTracker", remap = false)
public abstract class MixinTooltipScrollTracker {
    // Only the wheel calls the overloads without an amount, the keybinds pass their own
    @WrapMethod(method = {"scrollUp()V", "scrollDown()V", "scrollLeft()V", "scrollRight()V"}, remap = false)
    private static void polydium$holdWheelMove(Operation<Void> original) {
        if (!TooltipWheel.hold(original::call)) original.call();
    }
}
