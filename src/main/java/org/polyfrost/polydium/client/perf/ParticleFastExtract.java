package org.polyfrost.polydium.client.perf;

//? if >= 1.21.10 {
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?}
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleType;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class ParticleFastExtract {
    private static final String OP = "org.polyfrost.overflowparticles.";
    private static final String OA = "org.polyfrost.overflowanimations.";
    private static final String SODIUM_SPRITES = "net.caffeinemc.mods.sodium.mixin.features.textures.animations.tracking.TextureSheetParticleMixin";
    private static final Set<String> KNOWN = Set.of(
            OP + "mixin.client.Mixin_TrackRenderState#overflowparticles$updateRenderingEntityState",
            OP + "mixin.client.Mixin_ParticleFading#overflowparticle$fade",
            OP + "mixin.client.Mixin_ApplyCustomParticleColors#overflowparticles$customColor",
            OP + "mixin.client.Mixin_ParticleScaling#overflowparticles$overrideScale",
            OP + "mixin.client.Mixin_StaticParticleColor#overflowparticles$staticParticleColor",
            OA + "mixins.v1.entity.particles.smooth.MixinSingleQuadParticle_UpdateSprite#overflowanimations$extractSprite",
            SODIUM_SPRITES + "#sodium$tickSprite",
            SODIUM_SPRITES + "#afterSetSprite"
    );
    public static final int STATIC_LIGHT = 15728880;

    private static volatile int state;
    private static Set<String> extractSignatures;
    private static boolean overflowParticles, overflowAnimations, sodiumSprites;

    private ParticleFastExtract() {
    }

    public static boolean ready() {
        int s = state;
        if (s == 0) {
            synchronized (ParticleFastExtract.class) {
                s = state;
                if (s == 0) {
                    state = s = init() ? 1 : -1;
                }
            }
        }
        return s > 0;
    }

    private static boolean init() {
        boolean op = false, oa = false, sodium = false;
        Set<String> signatures = new HashSet<>();
        try {
            for (Method method : SingleQuadParticle.class.getDeclaredMethods()) {
                if (method.getReturnType() == void.class && method.getParameterCount() > 0 && method.getParameterTypes()[0] == QuadParticleRenderState.class) {
                    signatures.add(Arrays.toString(method.getParameterTypes()));
                }
                MixinMerged merged = method.getAnnotation(MixinMerged.class);
                if (merged == null) {
                    continue;
                }
                String hook = known(merged.mixin(), method.getName());
                if (hook != null) {
                    op |= hook.startsWith(OP);
                    oa |= hook.startsWith(OA);
                    sodium |= hook.endsWith("#sodium$tickSprite");
                } else if (!DirectVertexBuffers.harmless(merged.mixin(), method)) {
                    LoggerFactory.getLogger("polydium/perf").info("Fast particle extraction disabled: SingleQuadParticle is modified by {} ({})", merged.mixin(), method.getName());
                    return false;
                }
            }
            if ((op && Op.MOD_ENABLED == null) || (oa && Oa.ENABLED == null) || (sodium && Sodium.SHOULD_TICK == null)) {
                return false;
            }
        } catch (Throwable t) {
            LoggerFactory.getLogger("polydium/perf").warn("Fast particle extraction disabled", t);
            return false;
        }
        extractSignatures = Set.copyOf(signatures);
        overflowParticles = op;
        overflowAnimations = oa;
        sodiumSprites = sodium;
        LoggerFactory.getLogger("polydium/perf").info("Fast particle extraction ready (OverflowParticles {}, OverflowAnimations {}, Sodium sprites {})", op, oa, sodium);
        return true;
    }

    public static String known(String mixin, String name) {
        String handler = name.substring(name.indexOf('$', name.indexOf('$') + 1) + 1);
        String hook = mixin + "#" + handler;
        if (KNOWN.contains(hook)) {
            return hook;
        }
        hook = mixin + "#" + handler.substring(handler.indexOf('$') + 1);
        return KNOWN.contains(hook) ? hook : null;
    }

    public static boolean eligible(Class<?> type) {
        return ELIGIBLE.get(type);
    }

    private static final ClassValue<Boolean> ELIGIBLE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                for (Class<?> c = type; c != SingleQuadParticle.class; c = c.getSuperclass()) {
                    for (Method method : c.getDeclaredMethods()) {
                        if (extractSignatures.contains(Arrays.toString(method.getParameterTypes()))) {
                            return false;
                        }
                    }
                }
            } catch (LinkageError e) {
                return false;
            }
            return true;
        }
    };

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static float overflowScale(Particle particle) throws Throwable {
        if (!overflowParticles || !(boolean) Op.MOD_ENABLED.invokeExact()) {
            return 1.0F;
        }
        if ((boolean) Op.SHIELD.invokeExact()) {
            return Float.NaN;
        }
        Object config = (Object) Op.CONFIG.invokeExact(particle);
        if (config == null) {
            return 1.0F;
        }
        Object type = (Object) Op.TYPE.invokeExact(config);
        if ((!(boolean) Op.ENABLED.invokeExact(config) && type != Op.BLOCKS_TYPE)
                || ((boolean) Op.CUSTOM_COLOR.invokeExact(config) && type != Op.FOOTSTEP_TYPE)
                || (!(boolean) Op.FIREWORK.invokeExact(config) && ((boolean) Op.BLOCKS.invokeExact(config) ? (boolean) Op.BLOCK_FADE.invokeExact((Object) Op.BLOCK_SETTING.invokeExact()) : (boolean) Op.FADE.invokeExact(config)))) {
            return Float.NaN;
        }
        return (float) Op.SIZE.invokeExact(config);
    }

    public static boolean staticLight() throws Throwable {
        return overflowParticles && (boolean) Op.MOD_ENABLED.invokeExact() && (boolean) Op.STATIC_COLOR.invokeExact();
    }

    public static void smoothSprite(SingleQuadParticle particle) throws Throwable {
        if (overflowAnimations && Oa.SPRITES_ACCESSOR.isInstance(particle) && (boolean) Oa.ENABLED.invokeExact()
                && (boolean) Oa.SMOOTH.invokeExact((Object) Oa.FIXES.invokeExact((Object) Oa.INSTANCE.invokeExact()))) {
            particle.setSpriteFromAge((SpriteSet) (Object) Oa.SPRITES.invokeExact((Object) particle));
        }
    }

    public static void tickSprite(SingleQuadParticle particle, Object sprite) throws Throwable {
        if (sodiumSprites && (boolean) Sodium.SHOULD_TICK.invokeExact((Object) particle)) {
            Sodium.MARK_ACTIVE.invokeExact(Sodium.SPRITE_UTIL, sprite);
        }
    }

    private static MethodHandle getter(Class<?> owner, String name, Class<?> type) throws ReflectiveOperationException {
        return MethodHandles.lookup().findVirtual(owner, name, MethodType.methodType(type))
                .asType(MethodType.methodType(type.isPrimitive() ? type : Object.class, Object.class));
    }

    private static final class Op {
        static final MethodHandle MOD_ENABLED, SHIELD, STATIC_COLOR, CONFIG, ENABLED, CUSTOM_COLOR, TYPE, SIZE, FIREWORK, BLOCKS, FADE, BLOCK_SETTING, BLOCK_FADE;
        static final Object BLOCKS_TYPE, FOOTSTEP_TYPE;

        static {
            try {
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                Class<?> config = Class.forName(OP + "client.config.OverflowParticlesConfig");
                Class<?> manager = Class.forName(OP + "client.config.PerParticleConfigManager");
                Class<?> entry = Class.forName(OP + "client.config.ParticleConfig");
                Class<?> block = Class.forName(OP + "client.config.BlockParticleEntry");
                Class<?> info = Class.forName(OP + "client.particles.ParticleInfo");
                Class<?> vanilla = Class.forName(OP + "client.particles.VanillaParticles");
                Class<?> particleType = ParticleType.class;
                MOD_ENABLED = lookup.findStatic(config, "getModEnabled", MethodType.methodType(boolean.class));
                SHIELD = lookup.findStatic(config, "getParticleShield", MethodType.methodType(boolean.class));
                STATIC_COLOR = lookup.findStatic(config, "isStaticParticleColor", MethodType.methodType(boolean.class));
                CONFIG = lookup.findStatic(manager, "getConfig", MethodType.methodType(entry, Particle.class)).asType(MethodType.methodType(Object.class, Particle.class));
                ENABLED = getter(entry, "getEnabled", boolean.class);
                CUSTOM_COLOR = getter(entry, "getCustomColor", boolean.class);
                TYPE = getter(entry, "getParticleType", particleType);
                SIZE = getter(entry, "getSize", float.class);
                FIREWORK = getter(entry, "isFireworkTriggered", boolean.class);
                BLOCKS = getter(entry, "isBlocks", boolean.class);
                FADE = getter(entry, "getFade", boolean.class);
                BLOCK_SETTING = lookup.findStatic(manager, "getBlockSetting", MethodType.methodType(block)).asType(MethodType.methodType(Object.class));
                BLOCK_FADE = getter(block, "getFade", boolean.class);
                MethodHandle id = lookup.findVirtual(info, "getId", MethodType.methodType(particleType));
                BLOCKS_TYPE = id.invoke(vanilla.getField("BLOCKS").get(null));
                FOOTSTEP_TYPE = id.invoke(vanilla.getField("FOOTSTEP").get(null));
            } catch (Throwable t) {
                throw new ExceptionInInitializerError(t);
            }
        }
    }

    private static final class Oa {
        static final MethodHandle ENABLED, INSTANCE, FIXES, SMOOTH, SPRITES;
        static final Class<?> SPRITES_ACCESSOR;

        static {
            try {
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                Class<?> config = Class.forName(OA + "config.OverflowAnimationsConfig");
                Class<?> fixes = Class.forName(OA + "config.category.FixesConfigCategory");
                SPRITES_ACCESSOR = Class.forName(OA + "mixins.v1.entity.particles.smooth.SpritesAccessor");
                ENABLED = lookup.findStatic(Class.forName(OA + "OverflowAnimations"), "isEnabled", MethodType.methodType(boolean.class));
                INSTANCE = lookup.findStatic(config, "instance", MethodType.methodType(config)).asType(MethodType.methodType(Object.class));
                FIXES = lookup.findGetter(config, "fixes", fixes).asType(MethodType.methodType(Object.class, Object.class));
                SMOOTH = lookup.findGetter(fixes, "smoothParticles", boolean.class).asType(MethodType.methodType(boolean.class, Object.class));
                SPRITES = lookup.findVirtual(SPRITES_ACCESSOR, "overflowanimations$sprites", MethodType.methodType(SpriteSet.class)).asType(MethodType.methodType(Object.class, Object.class));
            } catch (Throwable t) {
                throw new ExceptionInInitializerError(t);
            }
        }
    }

    private static final class Sodium {
        static final MethodHandle SHOULD_TICK, MARK_ACTIVE;
        static final Object SPRITE_UTIL;

        static {
            try {
                Class<?> util = Class.forName("net.caffeinemc.mods.sodium.api.texture.SpriteUtil");
                Class<?> sprite = TextureAtlasSprite.class;
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                SHOULD_TICK = MethodHandles.privateLookupIn(SingleQuadParticle.class, lookup).findGetter(SingleQuadParticle.class, "shouldTickSprite", boolean.class)
                        .asType(MethodType.methodType(boolean.class, Object.class));
                MARK_ACTIVE = lookup.findVirtual(util, "markSpriteActive", MethodType.methodType(void.class, sprite)).asType(MethodType.methodType(void.class, Object.class, Object.class));
                SPRITE_UTIL = util.getField("INSTANCE").get(null);
            } catch (Throwable t) {
                throw new ExceptionInInitializerError(t);
            }
        }
    }
}
//?}
