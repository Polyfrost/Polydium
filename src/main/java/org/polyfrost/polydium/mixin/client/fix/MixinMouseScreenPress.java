package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.MouseHandler;
//? if >= 1.21.10
import net.minecraft.client.input.MouseButtonInfo;
import org.polyfrost.polydium.client.fix.MouseButtonResync;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(MouseHandler.class)
public abstract class MixinMouseScreenPress {
    //? if >= 1.21.10 {
    @WrapMethod(method = "onButton")
    private void polydium$trackPress(long window, MouseButtonInfo info, int action, Operation<Void> original) {
        MouseButtonResync.pressing = action == 1 ? info.button() : -1;
        try {
            original.call(window, info, action);
        } finally {
            MouseButtonResync.pressing = -1;
        }
    }
    //?} else {
    /*@WrapMethod(method = "onPress")
    private void polydium$trackPress(long window, int button, int action, int modifiers, Operation<Void> original) {
        MouseButtonResync.pressing = action == 1 ? button : -1;
        try {
            original.call(window, button, action, modifiers);
        } finally {
            MouseButtonResync.pressing = -1;
        }
    }
    *///?}
}
