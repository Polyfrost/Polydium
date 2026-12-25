package org.polyfrost.polydium.mixin.client.compat.schematicindex;

//? if 1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Announcements ask GLFW for a key name from a network thread once this is true. Before GLFW is initialized that
// leaves an error behind, and vanilla crashes on it while starting GLFW
@Pseudo
@Mixin(targets = "com.fudgedy.schematicindex.catalogue.ClientReady", remap = false)
public abstract class MixinSchematicIndexReady {
    @ModifyReturnValue(method = "ready()Z", at = @At("RETURN"), remap = false, require = 0)
    private static boolean polydium$waitForWindow(boolean ready) {
        return ready && Minecraft.getInstance().getWindow() != null;
    }
}
*///?}
