package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.11 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.gl.shader.uniform.GlUniformBool;
import org.lwjgl.opengl.GL30C;
import org.polyfrost.polydium.client.perf.RgssFarSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/^* Sends the RgssFarSkip flag to Sodium 0.8's OpenGL terrain shader. On Vulkan it is in SodiumVulkan's globals. ^/
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.shader.DefaultShaderInterface", remap = false)
public abstract class MixinRgssFarSkipUniform {
    @WrapOperation(method = "setupState", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/gl/shader/uniform/GlUniformBool;setBool(Z)V"), require = 0)
    private void polydium$rgssFarSkip(GlUniformBool uniform, boolean useRgss, Operation<Void> original) {
        int flag = RgssFarSkip.flag(useRgss);
        if (flag == 2)
            GL30C.glUniform1i(((GlUniformIndexAccessor) uniform).polydium$index(), flag);
        else
            original.call(uniform, useRgss);
    }
}
*///?}
