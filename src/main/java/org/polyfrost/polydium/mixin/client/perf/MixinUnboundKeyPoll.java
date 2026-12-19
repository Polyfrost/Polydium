package org.polyfrost.polydium.mixin.client.perf;

//? if < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.InputConstants;
//? if >= 1.21.9
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;

/^*
 * Mods that check whether a keybind is "physically down" (PolySprint, wWaypoints, ...) pass the bound key's
 * code straight to {@code InputConstants.isKeyDown}. For an unbound keybind that code is -1, so GLFW raises
 * GLFW_INVALID_ENUM and vanilla logs three error lines, every tick the mod polls. GLFW returns "released" for it
 * anyway, so answer that up front and skip the native call and the log spam.
 ^/
@Mixin(InputConstants.class)
public abstract class MixinUnboundKeyPoll {
    @WrapMethod(method = "isKeyDown")
    private static boolean polydium$inline$unboundKeyIsUp(/^? if >= 1.21.9 {^/Window/^?} else {^//^long^//^?}^/ window, int key, Operation<Boolean> original) {
        return key >= 0 && original.call(window, key);
    }
}
*///?}
