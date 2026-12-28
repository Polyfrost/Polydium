package org.polyfrost.polydium.mixin.client.fix;

//? if >= 1.21.8 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.opengl.BufferStorage;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.lwjgl.opengl.GL11C;
import org.polyfrost.polydium.client.fix.IntelGen7;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BufferStorage.class)
public abstract class MixinIntelGen7BufferStorage {
    // Gen7 drivers read back black from persistently mapped buffers, such as in screenshots
    @ModifyExpressionValue(method = "create", at = @At(value = "FIELD", target = "Lorg/lwjgl/opengl/GLCapabilities;GL_ARB_buffer_storage:Z", remap = false))
    private static boolean polydium$mutableOnIntelGen7(boolean supported) {
        return supported && !IntelGen7.matches(GlStateManager._getString(GL11C.GL_VENDOR), GlStateManager._getString(GL11C.GL_RENDERER), GlStateManager._getString(GL11C.GL_VERSION));
    }
}
*///?}
