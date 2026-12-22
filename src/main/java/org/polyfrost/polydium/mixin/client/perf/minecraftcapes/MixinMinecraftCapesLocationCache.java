//~ identifier
package org.polyfrost.polydium.mixin.client.perf.minecraftcapes;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

// The mod formats and validates the cape identifier up to three times per skin read
@Pseudo
@Mixin(targets = "net.minecraftcapes.player.PlayerHandler", remap = false)
public abstract class MixinMinecraftCapesLocationCache {
    @Unique
    private static final String POLYDIUM$IDENTIFIER = /*? if >= 26.1 {*/"Lnet/minecraft/resources/Identifier;fromNamespaceAndPath(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/resources/Identifier;"/*?} else {*//*"Lnet/minecraft/class_2960;method_60655(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/class_2960;"*//*?}*/;

    @Unique
    private Identifier polydium$staticLocation;

    @Unique
    private Object[] polydium$frameArgs;

    @Unique
    private String polydium$framePath;

    @Unique
    private Identifier polydium$frameLocation;

    // The static location depends only on the handler's final UUID
    @ModifyExpressionValue(method = "getCapeLocation", at = @At(value = "FIELD", target = "Lnet/minecraftcapes/player/PlayerHandler;hasStaticCape:Z", opcode = Opcodes.GETFIELD, remap = false), remap = false, require = 0, expect = 0)
    private boolean polydium$reuseStaticLocation(boolean hasStaticCape, @Cancellable CallbackInfoReturnable<Identifier> cir) {
        if (hasStaticCape && this.polydium$staticLocation != null) cir.setReturnValue(this.polydium$staticLocation);
        return hasStaticCape;
    }

    @ModifyExpressionValue(method = "getCapeLocation", at = @At(value = "INVOKE", target = POLYDIUM$IDENTIFIER, remap = false), remap = false, require = 0, expect = 0)
    private Identifier polydium$keepStaticLocation(Identifier location) {
        this.polydium$staticLocation = location;
        return location;
    }

    @WrapOperation(method = "getFrame", at = @At(value = "INVOKE", target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", remap = false), remap = false, require = 0, expect = 0)
    private String polydium$reuseFramePath(String format, Object[] args, Operation<String> original) {
        if (!Arrays.equals(args, this.polydium$frameArgs)) {
            this.polydium$framePath = original.call(format, args);
            this.polydium$frameArgs = args;
        }
        return this.polydium$framePath;
    }

    @WrapOperation(method = "getFrame", at = @At(value = "INVOKE", target = POLYDIUM$IDENTIFIER, remap = false), remap = false, require = 0, expect = 0)
    private Identifier polydium$reuseFrameLocation(String namespace, String path, Operation<Identifier> original) {
        Identifier location = this.polydium$frameLocation;
        if (location == null || !location.getPath().equals(path)) {
            location = original.call(namespace, path);
            this.polydium$frameLocation = location;
        }
        return location;
    }
}
