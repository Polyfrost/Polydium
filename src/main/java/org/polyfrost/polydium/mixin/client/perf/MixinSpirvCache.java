package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.pipeline.ShaderType;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.GlslCompiler;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.device.DeviceInfo;
//?} else {
/*import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.frontend.shaders.GlslCompiler;
*///?}
//? if >= 26.4 {
//?} else if >= 26.3 {
/*import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.frontend.shaders.SPIRVModule;
*///?} else {
/*import com.mojang.blaze3d.vulkan.glsl.IntermediaryShaderModule;
import com.mojang.renderpearl.util.ShaderCompileException;
import org.lwjgl.system.MemoryUtil;
*///?}
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderManager;
import org.polyfrost.polydium.client.perf.SpirvCache;
//? if < 26.4 {
/*import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;

import java.nio.ByteBuffer;
import java.nio.file.Path;

@SuppressWarnings("dangling-doc-comments") // the empty comment is a Stonecutter marker, not a doc comment
@Mixin(GlslCompiler.class)
public abstract class MixinSpirvCache {
    //? if >= 26.4 {
    @AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "compileToSpv")
    private ByteBuffer polydium$cacheSpirv(String name, String source, ShaderType type, ShaderDefines shaderDefines, ShaderSource shaderSource, DeviceInfo deviceInfo, Operation<ByteBuffer> original) {
        if (!(shaderSource instanceof ShaderManager.Configs configs)) {
            return original.call(name, source, type, shaderDefines, shaderSource, deviceInfo);
        }
        Path file = SpirvCache.file(deviceInfo.isZZeroToOne(), deviceInfo.features().shaderDrawParameters(), name, source, type, shaderDefines, configs);
        if (file == null) {
            return original.call(name, source, type, shaderDefines, shaderSource, deviceInfo);
        }
        ByteBuffer cached = SpirvCache.read(file);
        if (cached != null) {
            return cached;
        }
        ByteBuffer spirv = original.call(name, source, type, shaderDefines, shaderSource, deviceInfo);
        SpirvCache.write(file, spirv);
        return spirv;
    }
    //?} else if >= 26.3 {
    /*@Shadow
    @Final
    private boolean isZeroToOne;

    @Shadow
    @Final
    private boolean shaderDrawParameters;

    @AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "compileToSpv")
    private SpvModule polydium$cacheSpirv(String name, String source, ShaderType type, ShaderDefines shaderDefines, ShaderSource shaderSource, Operation<SpvModule> original) {
        if (!(shaderSource instanceof ShaderManager.Configs configs)) {
            return original.call(name, source, type, shaderDefines, shaderSource);
        }
        Path file = SpirvCache.file(this.isZeroToOne, this.shaderDrawParameters, name, source, type, shaderDefines, configs);
        if (file == null) {
            return original.call(name, source, type, shaderDefines, shaderSource);
        }
        ByteBuffer cached = SpirvCache.read(file);
        if (cached != null) {
            return new SPIRVModule(cached, type);
        }
        SpvModule module = original.call(name, source, type, shaderDefines, shaderSource);
        SpirvCache.write(file, module.spv());
        return module;
    }
    *///?} else {
    /*@AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "createIntermediary")
    private IntermediaryShaderModule polydium$cacheSpirv(String name, String source, ShaderType type, Operation<IntermediaryShaderModule> original) throws ShaderCompileException {
        Path file = SpirvCache.file(name, source, type);
        if (file == null) {
            return original.call(name, source, type);
        }
        ByteBuffer cached = SpirvCache.read(file);
        if (cached != null) {
            try {
                return IntermediaryShaderModule.createFromSpirv(name, cached);
            } catch (ShaderCompileException e) {
                MemoryUtil.memFree(cached);
            }
        }
        IntermediaryShaderModule module = original.call(name, source, type);
        ByteBuffer spirv = module.spirv();
        if (spirv != null) {
            SpirvCache.write(file, spirv);
        }
        return module;
    }
    *///?}
}
//?}
