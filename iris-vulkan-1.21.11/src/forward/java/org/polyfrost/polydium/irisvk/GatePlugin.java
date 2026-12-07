package org.polyfrost.polydium.irisvk;

import org.objectweb.asm.tree.ClassNode;
import org.polyfrost.polydium.iris.compat.sodium.SodiumMixinPlugin;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Turns every polydium-iris mixin off unless Iris is installed and the game starts on Polydium's Vulkan backend.
 */
public class GatePlugin implements IMixinConfigPlugin {
    private static final SodiumMixinPlugin SODIUM = new SodiumMixinPlugin();

    /**
     * Polydium's mixin plugin sets this in its onLoad, when it switches stock Iris off for the Vulkan backend.
     * Every onLoad runs before the first shouldApplyMixin.
     */
    public static boolean active() {
        return IrisVulkanGate.applied;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // sync.sh replaces Iris's own config plugins with this one, so their checks run here
        return active() && SODIUM.shouldApplyMixin(targetClassName, mixinClassName);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
