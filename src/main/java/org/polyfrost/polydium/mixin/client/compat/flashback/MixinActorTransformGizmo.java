package org.polyfrost.polydium.mixin.client.compat.flashback;

//? if >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.input.MouseButtonInfo;
import org.polyfrost.polydium.compat.FlashbackImGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.wsmoothie.flashbackstudio.ui.ActorTransformGizmo", remap = false)
public abstract class MixinActorTransformGizmo {
    @WrapMethod(method = "interceptMouseButton", remap = false, require = 0)
    private static boolean polydium$useReplayContext(MouseButtonInfo button, int action, Operation<Boolean> original) {
        Object previous = FlashbackImGui.enterReplayContext();
        try {
            return original.call(button, action);
        } finally {
            FlashbackImGui.leaveReplayContext(previous);
        }
    }
}
*///?}
