package org.polyfrost.polydium.mixin.client.perf.phonelink;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.client.perf.PhoneLinkAlarmFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.file.LinkOption;
import java.nio.file.Path;

@Pseudo
@Mixin(targets = "dev.phonelink.tools.Alarms", remap = false)
public class MixinPhoneLinkAlarmFileCheck {
    @WrapOperation(method = "tick()V", at = @At(value = "INVOKE", target = "Ldev/phonelink/tools/Alarms;file()Ljava/nio/file/Path;"), remap = false, require = 0)
    private static Path polydium$cachedAlarmFile(Operation<Path> original) {
        return PhoneLinkAlarmFile.path(original);
    }

    @WrapOperation(method = "tick()V", at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;exists(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z"), remap = false, require = 0)
    private static boolean polydium$alarmFileExistsOffThread(Path file, LinkOption[] options, Operation<Boolean> original) {
        return PhoneLinkAlarmFile.exists(file, options, original);
    }
}
