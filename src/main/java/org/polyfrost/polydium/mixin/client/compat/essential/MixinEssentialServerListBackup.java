package org.polyfrost.polydium.mixin.client.compat.essential;

//? if >= 26.3 {
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.nio.file.Path;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.polyfrost.polydium.compat.EssentialServerListBackup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerList.class, priority = 1500)
public abstract class MixinEssentialServerListBackup {
    @Inject(method = "load", at = @At("HEAD"))
    private void polydium$waitForEssentialBackup(CallbackInfo ci) {
        EssentialServerListBackup.flush();
    }

    @TargetHandler(mixin = "gg.essential.mixins.transformers.feature.per_server_settings.Mixin_PreserveCustomServerData", name = "backupServerList")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;write(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V"), require = 0, expect = 0)
    private void polydium$backupInBackground(CompoundTag tag, Path path, Operation<Void> original) {
        EssentialServerListBackup.submit(() -> original.call(tag, path));
    }
}
//?}
