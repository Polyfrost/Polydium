package org.polyfrost.polydium.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;
//? if >= 26.1
import java.util.function.Consumer;

@Mixin(CommandSuggestions.class)
public abstract class MixinCommandSuggestionsRenderThread {
    //? if >= 26.1 {
    @WrapOperation(method = "updateCommandInfo", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;thenAccept(Ljava/util/function/Consumer;)Ljava/util/concurrent/CompletableFuture;"))
    private <T> CompletableFuture<Void> polydium$updateUsageOnRenderThread(CompletableFuture<T> suggestions, Consumer<? super T> update, Operation<CompletableFuture<Void>> original) {
        Minecraft minecraft = Minecraft.getInstance();
        return original.call(suggestions, (Consumer<T>) result -> {
            if (minecraft.isSameThread())
                update.accept(result);
            else
                minecraft.execute(() -> update.accept(result));
        });
    }
    //?} else {
    /*@WrapOperation(method = "updateCommandInfo", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;thenRun(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> polydium$updateUsageOnRenderThread(CompletableFuture<?> suggestions, Runnable update, Operation<CompletableFuture<Void>> original) {
        Minecraft minecraft = Minecraft.getInstance();
        return original.call(suggestions, (Runnable) () -> {
            if (minecraft.isSameThread())
                update.run();
            else
                minecraft.execute(update);
        });
    }
    *///?}
}
