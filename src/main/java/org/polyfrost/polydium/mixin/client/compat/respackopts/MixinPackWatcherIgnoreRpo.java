package org.polyfrost.polydium.mixin.client.compat.respackopts;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.file.WatchEvent;
import java.util.List;

// Stands in for Respackopts' own redirect, which RespackoptsWatcherSwap cancels: saving a pack's .rpo config must not reload the pack list.
@Mixin(targets = "net.minecraft.client.gui.screens.packs.PackSelectionScreen$Watcher")
public abstract class MixinPackWatcherIgnoreRpo {
    @ModifyExpressionValue(method = "pollForChanges", at = @At(value = "INVOKE", target = "Ljava/nio/file/WatchKey;pollEvents()Ljava/util/List;"))
    private List<WatchEvent<?>> polydium$ignoreRpo(List<WatchEvent<?>> events) {
        return events.stream().filter(event -> !String.valueOf(event.context()).endsWith(".rpo")).toList();
    }
}
