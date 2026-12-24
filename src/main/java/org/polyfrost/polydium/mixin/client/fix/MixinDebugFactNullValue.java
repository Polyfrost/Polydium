package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.4 {
import net.minecraft.client.gui.components.debug.DebugFact;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(DebugFact.class)
public abstract class MixinDebugFactNullValue {
    // fixes MC-313899
    @ModifyVariable(method = "value(Ljava/lang/String;)Lnet/minecraft/client/gui/components/debug/DebugFact;", at = @At("HEAD"), argsOnly = true)
    private String polydium$nullValue(String value) {
        return value == null ? "unknown" : value;
    }
}
//?}
