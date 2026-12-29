package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import net.minecraft.util.Util;
//?} else
/*import net.minecraft.Util;*/
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Locale;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(Util.class)
public abstract class MixinUtilPlatformCache {
    @Unique
    private static final String polydium$osName = System.getProperty("os.name").toLowerCase(Locale.ROOT);

    // Skips original on purpose: the lowercased os.name is what gets cached
    @AllowInjector.OriginalCall(reason = "Returns the OS name computed once; the call it replaces lowercases it each time")
    @WrapOperation(method = "getPlatform", at = @At(value = "INVOKE", target = "Ljava/lang/String;toLowerCase(Ljava/util/Locale;)Ljava/lang/String;"))
    private static String polydium$cachedOsName(String osName, Locale locale, Operation<String> original) {
        return polydium$osName;
    }
}
