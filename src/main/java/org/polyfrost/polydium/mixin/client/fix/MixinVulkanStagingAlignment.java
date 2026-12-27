package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanTransientMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(VulkanTransientMemory.class)
public abstract class MixinVulkanStagingAlignment {
    @Unique
    private static final long POLYDIUM$LARGEST_TEXEL_SIZE = 16L;

    @ModifyVariable(method = {"allocateStaging", "allocateGpuMapped"}, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private long polydium$alignToTexel(long alignment) {
        return alignment == 1L ? POLYDIUM$LARGEST_TEXEL_SIZE : alignment;
    }
}
//?}
