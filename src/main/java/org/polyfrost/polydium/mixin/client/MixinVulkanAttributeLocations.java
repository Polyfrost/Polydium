package org.polyfrost.polydium.mixin.client;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vulkan.glsl.IntermediaryShaderModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// vanilla packs the locations of the inputs a shader declares, but the pipeline describes every attribute of the vertex format by its index
@Mixin(IntermediaryShaderModule.class)
public abstract class MixinVulkanAttributeLocations {
    @ModifyArg(method = "rebind", at = @At(value = "INVOKE", target = "Ljava/nio/IntBuffer;put(II)Ljava/nio/IntBuffer;", ordinal = 0), index = 1)
    private int polydium$locationByIndex(int packed, @Local(name = "i") int index) {
        return index;
    }
}
*///?}
