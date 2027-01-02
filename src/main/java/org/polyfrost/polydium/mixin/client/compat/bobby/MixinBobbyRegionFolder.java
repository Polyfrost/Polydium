package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds$World", remap = false)
public abstract class MixinBobbyRegionFolder {
    @Shadow
    public abstract Path directory();

    @WrapOperation(method = "writeRegionToDisk", at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;createDirectories(Ljava/nio/file/Path;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;"))
    private Path polydium$createWorldFolder(Path parent, FileAttribute<?>[] attributes, Operation<Path> original) {
        return original.call(this.directory(), attributes);
    }
}
