package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if < 1.21.11
/*import com.sun.jna.Pointer;*/
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.text2speech.NarratorMac", remap = false)
public abstract class MixinNarratorMacInit {
    //? if >= 1.21.11 {
    @ModifyExpressionValue(method = "init()V", at = @At(value = "INVOKE", target = "Lca/weblite/objc/RuntimeUtils;msg(Lcom/sun/jna/Pointer;Lcom/sun/jna/Pointer;[Ljava/lang/Object;)J"))
    private long polydium$rejectFailedInit(long synthesizer) {
        if (synthesizer == 0L) throw new IllegalStateException("NSSpeechSynthesizer failed to initialize");
        return synthesizer;
    }
    //?} else {
    /*@ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lca/weblite/objc/Proxy;send(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0))
    private Object polydium$rejectFailedInit(Object synthesizer) {
        if (synthesizer == null || synthesizer instanceof Pointer pointer && Pointer.nativeValue(pointer) == 0L)
            throw new IllegalStateException("NSSpeechSynthesizer failed to initialize");
        return synthesizer;
    }
    *///?}
}
