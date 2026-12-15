package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.util.ShaderCompileException;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.GlslCompiler;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.device.DeviceInfo;
//?} else {
/*import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.frontend.shaders.GlslCompiler;
*///?}
import net.minecraft.client.renderer.ShaderDefines;
import org.polyfrost.polydium.client.LegacyCoreShaders;
import org.spongepowered.asm.mixin.Mixin;

import java.nio.ByteBuffer;

@Mixin(GlslCompiler.class)
public abstract class MixinLegacyCoreShaderCompile {
    //? if >= 26.4 {
    @WrapMethod(method = "compileToSpv")
    private ByteBuffer polydium$fallBackOnFailure(String name, String source, ShaderType type, ShaderDefines shaderDefines, ShaderSource shaderSource, DeviceInfo deviceInfo, Operation<ByteBuffer> original) throws ShaderCompileException {
        return LegacyCoreShaders.compile(name, source, type, shaderSource, (src, sources) -> original.call(name, src, type, shaderDefines, sources, deviceInfo));
    }
    //?} else {
    /*@WrapMethod(method = "compileToSpv")
    private SpvModule polydium$fallBackOnFailure(String name, String source, ShaderType type, ShaderDefines shaderDefines, ShaderSource shaderSource, Operation<SpvModule> original) throws ShaderCompileException {
        return LegacyCoreShaders.compile(name, source, type, shaderSource, (src, sources) -> original.call(name, src, type, shaderDefines, sources));
    }
    *///?}
}
//?}
