package org.polyfrost.polydium.vulkan;

import org.polyfrost.polydium.compat.Mods;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.transformer.Config;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("PreferKotlin") // decides from a mixin config plugin which Iris mixins are applied
public final class IrisVulkanGate {
    // The 26.x ports hook Sodium code that 0.9.1 and older don't have
  public static final boolean PORT = Mods.loaded("polydium-iris-vulkan")/*? if >= 26.1 {*/ && !Mods.loadedBefore("sodium", "0.9.2-alpha")/*?}*/;
    public static boolean applied;

    private IrisVulkanGate() {
    }

    public static boolean placeholder() {
        return applied && !PORT;
    }

    public static boolean portRuns() {
        return applied && PORT;
    }

    public static void apply() {
        try {
            List<IMixinConfig> configs = new ArrayList<>();
            for (Config config : Mixins.getConfigs()) configs.add(config.getConfig());
            for (Object config : (List<?>) field(processor(), "pendingConfigs")) configs.add((IMixinConfig) config);

            for (IMixinConfig config : configs) {
                if (!config.getMixinPackage().startsWith("net.irisshaders.iris.")) continue;
                for (String list : new String[]{"mixinClasses", "mixinClassesClient", "mixinClassesServer"}) {
                    Field field = config.getClass().getDeclaredField(list);
                    field.setAccessible(true);
                    if (field.get(config) instanceof List<?> mixins) mixins.removeIf(mixin -> !mixin.equals("LevelRendererAccessor"));
                }
            }
            applied = true;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot switch Iris off for the Vulkan backend", e);
        }
    }

    static Object processor() throws ReflectiveOperationException {
        Field transformer = MixinEnvironment.class.getDeclaredField("transformer");
        transformer.setAccessible(true);
        return field(transformer.get(null), "processor");
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    static Object field(Object owner, String name) throws ReflectiveOperationException {
        for (int hop = 0; hop < 4; hop++) {
            Object delegate = null;
            for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    field.setAccessible(true);
                    if (field.getName().equals(name)) return field.get(owner);
                    if (field.get(owner) instanceof IMixinTransformer inner && inner != owner) delegate = inner;
                }
            }
            if (delegate == null) break;
            owner = delegate;
        }
        throw new NoSuchFieldException(name + " in " + owner.getClass().getName());
    }
}
