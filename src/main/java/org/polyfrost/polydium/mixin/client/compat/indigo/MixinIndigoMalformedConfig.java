package org.polyfrost.polydium.mixin.client.compat.indigo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.polyfrost.polydium.compat.IndigoConfigBackup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.Indigo", remap = false)
public abstract class MixinIndigoMalformedConfig {
    @WrapOperation(method = "<clinit>", at = @At(value = "INVOKE", target = "Ljava/util/Properties;load(Ljava/io/InputStream;)V"), remap = false, require = 0)
    private static void polydium$useDefaultsWhenMalformed(Properties properties, InputStream stream, Operation<Void> original) throws IOException {
        try {
            original.call(properties, stream);
        } catch (IllegalArgumentException e) {
            Path copy;

            try {
                copy = IndigoConfigBackup.copyAside(FabricLoader.getInstance().getConfigDir().resolve("fabric").resolve("indigo-renderer.properties"));
            } catch (IOException failure) {
                e.addSuppressed(failure);
                throw e;
            }

            properties.clear();
            throw new IOException("Malformed Indigo config, using defaults. The broken file was copied to " + copy, e);
        }
    }
}
