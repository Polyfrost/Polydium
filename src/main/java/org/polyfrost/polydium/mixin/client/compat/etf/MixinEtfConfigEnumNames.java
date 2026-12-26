package org.polyfrost.polydium.mixin.client.compat.etf;

import com.google.gson.GsonBuilder;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import org.polyfrost.polydium.compat.EnumNameTypeAdapterFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "traben.tconfig.TConfigHandler", remap = false)
public abstract class MixinEtfConfigEnumNames {
    @ModifyReceiver(
            method = {
                    "toJson(Ljava/lang/Object;)Ljava/lang/String;",
                    "fromJson(Ljava/lang/String;)Ltraben/tconfig/TConfig;",
                    "fromJson(Ljava/io/FileReader;)Ltraben/tconfig/TConfig;"
            },
            at = @At(value = "INVOKE", target = "Lcom/google/gson/GsonBuilder;create()Lcom/google/gson/Gson;"),
            remap = false,
            require = 0
    )
    private GsonBuilder polydium$enumNames(GsonBuilder builder) {
        return builder.registerTypeAdapterFactory(EnumNameTypeAdapterFactory.INSTANCE);
    }
}
