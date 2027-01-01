package org.polyfrost.polydium.mixin.client.compat.tooltipscroll;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.MouseHandler;
import org.polyfrost.polydium.compat.TooltipWheel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public abstract class MixinMouseHandlerTooltipWheel {
    @WrapMethod(method = "onScroll")
    private void polydium$holdTooltipMoves(long window, double horizontal, double vertical, Operation<Void> original) {
        TooltipWheel.begin();
        try {
            original.call(window, horizontal, vertical);
        } finally {
            TooltipWheel.end();
        }
    }

    @ModifyExpressionValue(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean polydium$moveTooltipIfUnused(boolean consumed) {
        TooltipWheel.screenAnswered(consumed);
        return consumed;
    }
}
