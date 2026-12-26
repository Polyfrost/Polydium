package org.polyfrost.polydium.mixin.client.perf.wwaypoints;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = "com.wwaypoints.client.sharing.SharingContextResolver", remap = false)
public abstract class MixinSharingContextResolver {
    @Unique
    private static final String USERNAME_REGEX = "[A-Za-z0-9_]{3,16}";

    // String.matches compiles the regex per player per tick
    @WrapOperation(method = "validUsername", at = @At(value = "INVOKE", target = "Ljava/lang/String;matches(Ljava/lang/String;)Z"), require = 0)
    private static boolean polydium$matchUsername(String value, String regex, Operation<Boolean> original) {
        if (!USERNAME_REGEX.equals(regex))
            return original.call(value, regex);
        int length = value.length();
        if (length < 3 || length > 16)
            return false;
        for (int i = 0; i < length; i++) {
            if (!polydium$usernameChar(value.charAt(i)))
                return false;
        }
        return true;
    }

    @Unique
    private static boolean polydium$usernameChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
    }

    @AllowInjector.OriginalCall(reason = "Stops at the first non-username character; the full string build is the cost")
    @WrapOperation(method = {"lambda$visiblePlayers$0", "lambda$visiblePlayers$1"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;", remap = true), require = 0)
    private static @Nullable String polydium$usernameOrNull(Component component, Operation<String> original) {
        StringBuilder builder = new StringBuilder(16);
        Optional<?> stopped = component./*? if >= 26.4 {*/visitUnbounded/*?} else {*//*visit*//*?}*/(contents -> {
            if (builder.length() + contents.length() > 16)
                return FormattedText.STOP_ITERATION;
            for (int i = 0; i < contents.length(); i++) {
                if (!polydium$usernameChar(contents.charAt(i)))
                    return FormattedText.STOP_ITERATION;
            }
            builder.append(contents);
            return Optional.empty();
        });
        return stopped.isEmpty() && builder.length() >= 3 ? builder.toString() : null;
    }

    @WrapOperation(method = "visiblePlayers", at = @At(value = "INVOKE", target = "Ljava/util/List;sort(Ljava/util/Comparator;)V"), require = 0)
    private static void polydium$sortWithoutLowercasing(List<String> list, Comparator<? super String> comparator, Operation<Void> original) {
        original.call(list, String.CASE_INSENSITIVE_ORDER);
    }
}
