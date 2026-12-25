package org.polyfrost.polydium.mixin.client.perf.phonelink;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

import java.nio.file.LinkOption;
import java.nio.file.Path;

@Pseudo
@Mixin(targets = "dev.phonelink.tools.Alarms", remap = false)
public class MixinPhoneLinkAlarmFileCheck {
    @AllowInjector.OriginalCall(reason = "Skips the file check it replaces, which goes to the disk every tick")
    @WrapOperation(
            method = "tick()V",
            slice = @Slice(from = @At(value = "INVOKE", target = "Ldev/phonelink/tools/Alarms;file()Ljava/nio/file/Path;")),
            at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;exists(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z", ordinal = 0),
            remap = false,
            require = 0
    )
    private static boolean polydium$loadAlarmsOnce(Path file, LinkOption[] options, Operation<Boolean> original) {
        return true;
    }
}
