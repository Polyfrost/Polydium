package org.polyfrost.polydium.mixin.client.compat.essential;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
//? if >= 1.21.11 {
import net.minecraft.util.thread.ConsecutiveExecutor;
//?} else
/*import net.minecraft.util.thread.ProcessorMailbox;*/
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ServerList.class, priority = 1500)
public abstract class MixinEssentialServerListBackup {
    @Shadow
    @Final
    private static Logger LOGGER;

    //? if >= 1.21.11 {
    @Shadow
    @Final
    private static ConsecutiveExecutor IO_EXECUTOR;
    //?} else {
    /*@Shadow
    @Final
    private static ProcessorMailbox<Runnable> IO_MAILBOX;
    *///?}

    @Unique
    private static final AtomicReference<CompoundTag> polydium$pendingBackup = new AtomicReference<>();

    @TargetHandler(mixin = "gg.essential.mixins.transformers.feature.per_server_settings.Mixin_PreserveCustomServerData", name = "backupServerList")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;write(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V"), require = 0, expect = 0)
    private void polydium$backupInBackground(CompoundTag tag, Path path, Operation<Void> original) {
        polydium$pendingBackup.set(tag);
        Runnable write = () -> {
            try {
                original.call(tag, path);
            } catch (Throwable t) {
                LOGGER.error("Couldn't write the Essential server list backup", t);
            } finally {
                polydium$pendingBackup.compareAndSet(tag, null);
            }
        };
        //? if >= 1.21.11 {
        IO_EXECUTOR.schedule(write);
        //?} else
        /*IO_MAILBOX.tell(write);*/
    }

    @TargetHandler(mixin = "gg.essential.mixins.transformers.feature.per_server_settings.Mixin_PreserveCustomServerData", name = "validateAndRestoreServerList")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;read(Ljava/nio/file/Path;)Lnet/minecraft/nbt/CompoundTag;"), require = 0, expect = 0)
    private CompoundTag polydium$readPendingBackup(Path path, Operation<CompoundTag> original) {
        CompoundTag pending = polydium$pendingBackup.get();
        return pending != null ? pending.copy() : original.call(path);
    }
}
