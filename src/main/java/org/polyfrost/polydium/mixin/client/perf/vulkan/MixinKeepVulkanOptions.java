package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.DataFixer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

@Mixin(value = Options.class, priority = 900)
public abstract class MixinKeepVulkanOptions {
    @Unique
    private static final String KEY = "preferredGraphicsBackend";

    @Shadow
    public abstract OptionInstance<PreferredGraphicsApi> preferredGraphicsBackend();

    @Shadow
    public boolean startedCleanly;

    @Unique
    private boolean polydium$backendInFile;

    @WrapOperation(method = "dataFix", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/datafix/DataFixTypes;updateToCurrentVersion(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag polydium$keepBackend(DataFixTypes type, DataFixer fixer, CompoundTag tag, int version, Operation<CompoundTag> original) {
        String api = EarlyVulkan.graphicsApi();
        String backend = tag.getString(KEY).orElse("vulkan".equals(api) || "opengl".equals(api) ? '"' + api + '"' : null);
        this.polydium$backendInFile = version >= EarlyVulkan.BACKEND_FIX_VERSION && tag.getString(KEY).isPresent();
        CompoundTag fixed = original.call(type, fixer, tag, version);
        if (backend != null && polydium$resetByFix(version, backend) && !(backend.contains("vulkan") && EarlyVulkan.failed()))
            fixed.putString(KEY, backend);
        return fixed;
    }

    @SuppressWarnings("UnusedVariable") // only read on some Minecraft versions
    @Unique
    private static boolean polydium$resetByFix(int version, String backend) {
        if (version < EarlyVulkan.BACKEND_FIX_VERSION)
            return true;
        //? if >= 26.4 {
        return version < EarlyVulkan.FORCE_DEFAULT_FIX_VERSION && backend.contains("vulkan");
        //?} else {
        /*return false;
        *///?}
    }

    @Unique
    private @Nullable PreferredGraphicsApi polydium$sharedBackend;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void polydium$removeCreatedOptions(Minecraft minecraft, File gameDirectory, CallbackInfo ci) {
        EarlyVulkan.removeCreatedOptions();
        PreferredGraphicsApi backend = this.preferredGraphicsBackend().get();
        this.polydium$sharedBackend = backend;
        // An older Minecraft version drops the backend from a shared options.txt, and then only the saved API is left
        if (this.polydium$backendInFile && this.startedCleanly && backend != PreferredGraphicsApi.DEFAULT
                && !backend.getSerializedName().equals(EarlyVulkan.graphicsApi()))
            EarlyVulkan.setGraphicsApi(backend.getSerializedName());
    }

    @Inject(method = "save", at = @At("HEAD"))
    private void polydium$shareBackend(CallbackInfo ci) {
        PreferredGraphicsApi backend = this.preferredGraphicsBackend().get();
        if (backend != PreferredGraphicsApi.OPENGL)
            EarlyVulkan.vanillaOpenGl = false;
        if (this.polydium$sharedBackend == null || (backend == this.polydium$sharedBackend && EarlyVulkan.graphicsApiSaved())
                || EarlyVulkan.vanillaOpenGl)
            return;
        if (backend != this.polydium$sharedBackend)
            EarlyVulkan.playerPickedGraphicsApi();
        this.polydium$sharedBackend = backend;
        EarlyVulkan.setGraphicsApi(backend.getSerializedName());
    }
}
//?}
