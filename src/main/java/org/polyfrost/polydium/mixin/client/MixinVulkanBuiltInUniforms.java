package org.polyfrost.polydium.mixin.client;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vulkan.glsl.GlslCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(GlslCompiler.class)
public abstract class MixinVulkanBuiltInUniforms {
    @ModifyExpressionValue(
        method = "addToBindGroup",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/BindGroupLayout;flattenUniforms(Ljava/util/List;)Ljava/util/List;", ordinal = 0)
    )
    private static List<BindGroupLayout.UniformDescription> polydium$allowBuiltInUniforms(List<BindGroupLayout.UniformDescription> uniforms) {
        List<BindGroupLayout.UniformDescription> result = null;
        for (String name : GlProgram.BUILT_IN_UNIFORMS) {
            if (uniforms.stream().anyMatch(uniform -> uniform.name().equals(name))) continue;
            if (result == null) result = new ArrayList<>(uniforms);
            result.add(new BindGroupLayout.UniformDescription(name, UniformType.UNIFORM_BUFFER));
        }
        return result == null ? uniforms : result;
    }
}
*///?}
