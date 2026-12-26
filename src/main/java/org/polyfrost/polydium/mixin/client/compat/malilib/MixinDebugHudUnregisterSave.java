package org.polyfrost.polydium.mixin.client.compat.malilib;

//? if >= 1.21.11 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import java.util.Map;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "fi.dy.masa.malilib.util.game.DebugHudUtils", remap = false)
public abstract class MixinDebugHudUnregisterSave {
    @WrapOperation(method = "unregister", at = @At(value = "INVOKE", target = "Ljava/util/Map;remove(Ljava/lang/Object;)Ljava/lang/Object;"), remap = false, require = 0)
    private static Object polydium$trackRemoval(Map<?, ?> map, Object id, Operation<Object> original, @Share("unchanged") LocalBooleanRef unchanged) {
        Object removed = original.call(map, id);
        unchanged.set(removed == null);
        return removed;
    }

    @WrapOperation(
        method = "unregister",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;save()V", remap = true),
        remap = false, require = 0
    )
    private static void polydium$skipUnchangedSave(DebugScreenEntryList entries, Operation<Void> original, @Share("unchanged") LocalBooleanRef unchanged) {
        if (!unchanged.get())
            original.call(entries);
    }
}
*///?}
