package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.util.ShaderCompileException;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.renderpearl.api.device.GpuDevice;
import org.lwjgl.system.MemoryUtil;
import java.nio.ByteBuffer;
//?} else {
/*import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.frontend.shaders.GlslCompiler;
import com.mojang.renderpearl.frontend.shaders.PipelineBuilder;
import com.mojang.renderpearl.frontend.shaders.SPIRVModule;
import net.minecraft.client.renderer.ShaderDefines;
*///?}
import org.polyfrost.polydium.client.SpirvUnwrittenInputs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.EnumMap;

@Mixin(PipelineBuilder.class)
public abstract class MixinUnwrittenFragmentInputs {
    @Unique
    private static final Logger polydium$LOGGER = LoggerFactory.getLogger("Polydium");

    //? if >= 26.4 {
    @WrapOperation(method = "generateBackendCreateInfo", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;createSpvModule"))
    private SpvModule polydium$zeroFillUnwrittenInputs(GpuDevice device, String name, ByteBuffer spirv, ShaderType type, String entryPoint, Operation<SpvModule> original, @Local EnumMap<ShaderType, SpvModule> shaderSources) throws ShaderCompileException {
        SpvModule vertex = shaderSources.get(ShaderType.VERTEX);
        if (type == ShaderType.FRAGMENT && vertex != null) {
            SpirvUnwrittenInputs.Result result = SpirvUnwrittenInputs.zeroFill(spirv, polydium$unwrittenBy(vertex));
            if (result != null) {
                polydium$warn(name, result);
                MemoryUtil.memFree(spirv);
                spirv = result.spirv();
            }
        }
        return original.call(device, name, spirv, type, entryPoint);
    }
    //?} else {
    /*@WrapOperation(method = "generateBackendCreateInfo", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/frontend/shaders/GlslCompiler;compileToSpv"))
    private SpvModule polydium$zeroFillUnwrittenInputs(GlslCompiler compiler, String name, String source, ShaderType type, ShaderDefines defines, ShaderSource shaderSource, Operation<SpvModule> original, @Local EnumMap<ShaderType, SpvModule> shaderSources) throws ShaderCompileException {
        SpvModule module = original.call(compiler, name, source, type, defines, shaderSource);
        SpvModule vertex = shaderSources.get(ShaderType.VERTEX);
        if (type == ShaderType.FRAGMENT && vertex != null) {
            SpirvUnwrittenInputs.Result result = SpirvUnwrittenInputs.zeroFill(module.spv(), polydium$unwrittenBy(vertex));
            if (result != null) {
                polydium$warn(name, result);
                module.close();
                return new SPIRVModule(result.spirv(), type);
            }
        }
        return module;
    }
    *///?}

    @Unique
    private static SpirvUnwrittenInputs.Filter polydium$unwrittenBy(SpvModule vertex) throws ShaderCompileException {
        IntSet written = new IntOpenHashSet();
        for (SpvModule.Reflection.InterfaceVariable output : vertex.reflect().outputs()) {
            SpvModule.Reflection.Type type = output.type();
            int slots = 1;
            for (int i = 0; i < type.arrayDimensions(); i++) {
                slots *= type.arrayLength(i);
            }
            for (int i = 0; i < slots; i++) {
                written.add(output.location() + i);
            }
        }
        return (name, location, slots) -> {
            for (int i = 0; i < slots; i++) {
                if (!written.contains(location + i)) return true;
            }
            return false;
        };
    }

    @Unique
    private static void polydium$warn(String fragment, SpirvUnwrittenInputs.Result result) {
        polydium$LOGGER.warn("Fragment shader {} reads inputs its vertex shader doesn't write, using zero for them: {}", fragment, result.names());
    }
}
//?} else if >= 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vulkan.VulkanDevice;
import com.mojang.blaze3d.vulkan.glsl.IntermediaryShaderModule;
import com.mojang.blaze3d.vulkan.glsl.SpvVariable;
import com.mojang.renderpearl.frontend.shaders.GlslCompiler;
import com.mojang.renderpearl.util.ShaderCompileException;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.client.SpirvUnwrittenInputs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashSet;
import java.util.Set;

@Mixin(GlslCompiler.class)
public abstract class MixinUnwrittenFragmentInputs {
    @Unique
    private static final Logger polydium$LOGGER = LoggerFactory.getLogger("Polydium");

    @WrapMethod(method = "compile")
    private GlslCompiler.CompiledModules polydium$zeroFillUnwrittenInputs(VulkanDevice device, RenderPipeline pipeline, IntermediaryShaderModule vertex, IntermediaryShaderModule fragment, Operation<GlslCompiler.CompiledModules> original) throws ShaderCompileException {
        if (fragment.spirv() == null) {
            return original.call(device, pipeline, vertex, fragment);
        }
        Set<String> written = new HashSet<>();
        for (SpvVariable output : vertex.outputs()) {
            written.add(output.name());
        }
        SpirvUnwrittenInputs.Result result = SpirvUnwrittenInputs.zeroFill(fragment.spirv(), (name, location, slots) -> !written.contains(name));
        if (result == null) {
            return original.call(device, pipeline, vertex, fragment);
        }
        polydium$LOGGER.warn("Fragment shader {} reads inputs its vertex shader doesn't write, using zero for them: {}", fragment.name(), result.names());
        IntermediaryShaderModule zeroFilled;
        try {
            zeroFilled = IntermediaryShaderModule.createFromSpirv(fragment.name(), result.spirv());
        } catch (ShaderCompileException e) {
            MemoryUtil.memFree(result.spirv());
            throw e;
        }
        try (zeroFilled) {
            return original.call(device, pipeline, vertex, zeroFilled);
        }
    }
}
*///?}
