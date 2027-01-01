package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import org.polyfrost.polydium.client.perf.ZipPackIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(FilePackResources.class)
public abstract class MixinZipPackIndex {
    @Shadow
    protected abstract String addPrefix(String path);

    @AllowInjector.OriginalCall(reason = "Lists entries from a prebuilt index; the full zip scan it replaces is the cost")
    @WrapOperation(method = "listResources", at = @At(value = "INVOKE", target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"))
    private Enumeration<? extends ZipEntry> polydium$listFromIndex(
            ZipFile zipFile,
            Operation<Enumeration<? extends ZipEntry>> original,
            PackType type,
            String namespace,
            String directory
    ) {
        return ZipPackIndex.entries(zipFile, this.addPrefix(type.getDirectory() + "/" + namespace + "/") + directory + "/");
    }
}
//?}
