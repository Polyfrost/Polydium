package org.polyfrost.polydium.mixin.client.compat.bobby;

//? if >= 1.21.11 && < 26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.compat.BobbyLastAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;

@Mixin(targets = "de.johni0702.minecraft.bobby.FakeChunkStorage", remap = false)
public abstract class MixinBobbyStorageOpen {
    @Unique
    private static final String polydium$LAST_ACCESS = "Lde/johni0702/minecraft/bobby/FakeChunkStorage;lastAccess:Lde/johni0702/minecraft/bobby/LastAccessFile;";

    // stays null for the fallback world, which has no last_access file
    @Unique
    private @Nullable BobbyLastAccess polydium$lastAccess;

    @AllowInjector.OriginalCall(reason = "The folder is created off the render thread, right before last_access is opened in it")
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;createDirectories(Ljava/nio/file/Path;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;"))
    private Path polydium$createFolderLater(Path directory, FileAttribute<?>[] attributes, Operation<Path> original) {
        return directory;
    }

    @Coerce
    @WrapOperation(method = "<init>", at = @At(value = "NEW", target = "(Ljava/nio/file/Path;)Lde/johni0702/minecraft/bobby/LastAccessFile;"))
    private @Nullable Object polydium$openLater(Path directory, Operation<Object> original) {
        this.polydium$lastAccess = new BobbyLastAccess(() -> {
            polydium$createFolder(directory);
            return original.call(directory);
        });
        return null;
    }

    @Unique
    private static void polydium$createFolder(Path directory) {
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // a missed read would leave regions looking unused, and Bobby deletes those, so every read has to be found
    @Coerce
    @WrapOperation(method = {"save", "loadTag*"}, at = @At(value = "FIELD", target = polydium$LAST_ACCESS, opcode = Opcodes.GETFIELD), require = 4)
    private @Nullable Object polydium$keepEarlyAccess(@Coerce Object storage, Operation<Object> original, ChunkPos pos) {
        BobbyLastAccess lastAccess = this.polydium$lastAccess;
        return lastAccess == null ? original.call(storage) : lastAccess.fileOrKeep(pos.getRegionX(), pos.getRegionZ());
    }

    @Coerce
    @WrapOperation(method = "close", at = @At(value = "FIELD", target = polydium$LAST_ACCESS, opcode = Opcodes.GETFIELD), require = 3)
    private @Nullable Object polydium$waitBeforeClose(@Coerce Object storage, Operation<Object> original) {
        BobbyLastAccess lastAccess = this.polydium$lastAccess;
        return lastAccess == null ? original.call(storage) : lastAccess.await();
    }

    // lists the folder, on Bobby's own upgrade thread
    @Inject(method = "upgrade", at = @At("HEAD"))
    private void polydium$waitBeforeUpgrade(CallbackInfo ci) {
        BobbyLastAccess lastAccess = this.polydium$lastAccess;
        if (lastAccess != null) lastAccess.await();
    }
}
*///?}
