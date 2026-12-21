package org.polyfrost.polydium.mixin.client.compat.imgui;

import org.polyfrost.polydium.compat.ImGuiArm64Natives;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "imgui.moulberry90.ImGui", remap = false)
public abstract class MixinImGuiArm64Native {
    @ModifyArg(method = "tryLoadFromClasspath", at = @At(value = "INVOKE", target = "Ljava/lang/ClassLoader;getResourceAsStream(Ljava/lang/String;)Ljava/io/InputStream;"), remap = false, require = 0)
    private static String polydium$arm64Native(String path) {
        return ImGuiArm64Natives.resource(path);
    }
}
