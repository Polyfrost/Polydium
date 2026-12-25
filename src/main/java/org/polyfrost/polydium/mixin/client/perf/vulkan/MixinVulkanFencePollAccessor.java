package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = {"com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder$1", "com.mojang.renderpearl.backend.opengl.GlFence"})
public interface MixinVulkanFencePollAccessor {
    @AllowInjector.VanillaAccessor(reason = "One target is an anonymous class, which Java source cannot name")
    @Accessor("submitIndex")
    long polydium$submitIndex();
}
//?}
