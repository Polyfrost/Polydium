package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import net.minecraft.client.particle.Particle
import net.minecraft.client.particle.SingleQuadParticle
import net.minecraft.client.particle.SpriteSet
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState
//?} else {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState
*///?}
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.core.particles.ParticleType
import org.slf4j.LoggerFactory
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Method
import java.util.Arrays

object ParticleFastExtract {
    internal const val OP = "org.polyfrost.overflowparticles."
    internal const val OA = "org.polyfrost.overflowanimations."
    private const val SODIUM_SPRITES = "net.caffeinemc.mods.sodium.mixin.features.textures.animations.tracking.TextureSheetParticleMixin"
    private val KNOWN = setOf("${OP}mixin.client.Mixin_TrackRenderState#overflowparticles\$updateRenderingEntityState", "${OP}mixin.client.Mixin_ParticleFading#overflowparticle\$fade", "${OP}mixin.client.Mixin_ApplyCustomParticleColors#overflowparticles\$customColor", "${OP}mixin.client.Mixin_ParticleScaling#overflowparticles\$overrideScale", "${OP}mixin.client.Mixin_StaticParticleColor#overflowparticles\$staticParticleColor", "${OA}mixins.v1.entity.particles.smooth.MixinSingleQuadParticle_UpdateSprite#overflowanimations\$extractSprite", "$SODIUM_SPRITES#sodium\$tickSprite", "$SODIUM_SPRITES#afterSetSprite")
    const val STATIC_LIGHT = 15728880

    @Volatile private var state = 0

    @JvmField internal var extractSignatures: Set<String> = setOf()
    private var overflowParticles = false
    private var overflowAnimations = false
    private var sodiumSprites = false

    @JvmStatic fun ready(): Boolean {
        var s = state
        if (s == 0) {
            synchronized(ParticleFastExtract::class.java) {
                s = state
                if (s == 0) {
                    s = if (init()) 1 else -1
                    state = s
                }
            }
        }
        return s > 0
    }

    @JvmStatic private fun init(): Boolean {
        var op = false
        var oa = false
        var sodium = false
        val signatures = HashSet<String>()
        try {
            for (method in SingleQuadParticle::class.java.declaredMethods) {
                if (method.returnType === Void.TYPE && method.parameterCount > 0 && method.parameterTypes[0] === QuadParticleRenderState::class.java) {
                    signatures.add(Arrays.toString(method.parameterTypes))
                }
                val merged = method.getAnnotation(MixinMerged::class.java)
                if (merged == null) {
                    continue
                }
                val hook = known(merged.mixin, method.name)
                if (hook != null) {
                    op = op or hook.startsWith(OP)
                    oa = oa or hook.startsWith(OA)
                    sodium = sodium or hook.endsWith("#sodium\$tickSprite")
                } else if (!DirectVertexBuffers.harmless(merged.mixin, method)) {
                    LoggerFactory.getLogger("polydium/perf").info("Fast particle extraction disabled: SingleQuadParticle is modified by {} ({})", merged.mixin, method.name)
                    return false
                }
            }
            // loads the handles now, so a missing member turns the fast path off instead of failing mid-frame
            if (op)
                Op.MOD_ENABLED
            if (oa)
                Oa.ENABLED
            if (sodium)
                Sodium.SHOULD_TICK
        } catch (t: Throwable) {
            LoggerFactory.getLogger("polydium/perf").warn("Fast particle extraction disabled", t)
            return false
        }
        extractSignatures = java.util.Set.copyOf(signatures)
        overflowParticles = op
        overflowAnimations = oa
        sodiumSprites = sodium
        LoggerFactory.getLogger("polydium/perf").info("Fast particle extraction ready (OverflowParticles {}, OverflowAnimations {}, Sodium sprites {})", op, oa, sodium)
        return true
    }

    @JvmStatic fun known(mixin: String, name: String): String? {
        val handler = name.substring(name.indexOf('$', name.indexOf('$') + 1) + 1)
        var hook = "$mixin#$handler"
        if (KNOWN.contains(hook)) {
            return hook
        }
        hook = "$mixin#${handler.substring(handler.indexOf('$') + 1)}"
        return if (KNOWN.contains(hook)) hook else null
    }

    @JvmStatic fun eligible(type: Class<*>): Boolean = ELIGIBLE.get(type)

    private val ELIGIBLE: ClassValue<Boolean> = object : ClassValue<Boolean>() {
        override fun computeValue(type: Class<*>): Boolean {
            try {
                var c: Class<*> = type
                while (c !== SingleQuadParticle::class.java) {
                    for (method in c.declaredMethods) {
                        if (extractSignatures.contains(Arrays.toString(method.parameterTypes))) {
                            return false
                        }
                    }
                    c = c.superclass
                }
            } catch (ignored: LinkageError) {
                return false
            }
            return true
        }
    }

    @JvmStatic fun overflowScale(particle: Particle): Float {
        if (!overflowParticles || !(Op.MOD_ENABLED.invokeExact() as Boolean)) {
            return 1.0F
        }
        if (Op.SHIELD.invokeExact() as Boolean) {
            return Float.NaN
        }
        val config = Op.CONFIG.invokeExact(particle)
        if (config == null) {
            return 1.0F
        }
        val type = Op.TYPE.invokeExact(config)
        if ((!(Op.ENABLED.invokeExact(config) as Boolean) && type !== Op.BLOCKS_TYPE)
            || (Op.CUSTOM_COLOR.invokeExact(config) as Boolean && type !== Op.FOOTSTEP_TYPE)
            || (!(Op.FIREWORK.invokeExact(config) as Boolean) && (if (Op.BLOCKS.invokeExact(config) as Boolean) Op.BLOCK_FADE.invokeExact(Op.BLOCK_SETTING.invokeExact() as Any) as Boolean else Op.FADE.invokeExact(config) as Boolean))) {
            return Float.NaN
        }
        return Op.SIZE.invokeExact(config) as Float
    }

    @JvmStatic fun staticLight(): Boolean = overflowParticles && (Op.MOD_ENABLED.invokeExact() as Boolean) && (Op.STATIC_COLOR.invokeExact() as Boolean)

    @JvmStatic fun smoothSprite(particle: SingleQuadParticle) {
        val target: Any = particle // the exact call's signature takes an Object
        if (overflowAnimations && Oa.SPRITES_ACCESSOR.isInstance(particle) && (Oa.ENABLED.invokeExact() as Boolean)
            && (Oa.SMOOTH.invokeExact(Oa.FIXES.invokeExact(Oa.INSTANCE.invokeExact() as Any) as Any) as Boolean)) {
            particle.setSpriteFromAge((Oa.SPRITES.invokeExact(target)).uncheckedCast<SpriteSet>())
        }
    }

    @JvmStatic fun tickSprite(particle: SingleQuadParticle, sprite: Any?) {
        val target: Any = particle // the exact call's signature takes an Object
        if (sodiumSprites && (Sodium.SHOULD_TICK.invokeExact(target) as Boolean)) {
            Sodium.MARK_ACTIVE.invokeExact(Sodium.SPRITE_UTIL, sprite)
        }
    }

    @JvmStatic internal fun getter(owner: Class<*>, name: String, type: Class<*>): MethodHandle {
        return MethodHandles.lookup().findVirtual(owner, name, MethodType.methodType(type))
            .asType(MethodType.methodType(if (type.isPrimitive) type else Any::class.java, Any::class.java))
    }

    private object Op {
        @JvmField val MOD_ENABLED: MethodHandle

        @JvmField val SHIELD: MethodHandle

        @JvmField val STATIC_COLOR: MethodHandle

        @JvmField val CONFIG: MethodHandle

        @JvmField val ENABLED: MethodHandle

        @JvmField val CUSTOM_COLOR: MethodHandle

        @JvmField val TYPE: MethodHandle

        @JvmField val SIZE: MethodHandle

        @JvmField val FIREWORK: MethodHandle

        @JvmField val BLOCKS: MethodHandle

        @JvmField val FADE: MethodHandle

        @JvmField val BLOCK_SETTING: MethodHandle

        @JvmField val BLOCK_FADE: MethodHandle

        @JvmField val BLOCKS_TYPE: Any

        @JvmField val FOOTSTEP_TYPE: Any

        init {
            try {
                val lookup = MethodHandles.lookup()
                val config = Class.forName("${OP}client.config.OverflowParticlesConfig")
                val manager = Class.forName("${OP}client.config.PerParticleConfigManager")
                val entry = Class.forName("${OP}client.config.ParticleConfig")
                val block = Class.forName("${OP}client.config.BlockParticleEntry")
                val info = Class.forName("${OP}client.particles.ParticleInfo")
                val vanilla = Class.forName("${OP}client.particles.VanillaParticles")
                val particleType = ParticleType::class.java
                MOD_ENABLED = lookup.findStatic(config, "getModEnabled", MethodType.methodType(Boolean::class.java))
                SHIELD = lookup.findStatic(config, "getParticleShield", MethodType.methodType(Boolean::class.java))
                STATIC_COLOR = lookup.findStatic(config, "isStaticParticleColor", MethodType.methodType(Boolean::class.java))
                CONFIG = lookup.findStatic(manager, "getConfig", MethodType.methodType(entry, Particle::class.java)).asType(MethodType.methodType(Any::class.java, Particle::class.java))
                ENABLED = getter(entry, "getEnabled", Boolean::class.java)
                CUSTOM_COLOR = getter(entry, "getCustomColor", Boolean::class.java)
                TYPE = getter(entry, "getParticleType", particleType)
                SIZE = getter(entry, "getSize", Float::class.java)
                FIREWORK = getter(entry, "isFireworkTriggered", Boolean::class.java)
                BLOCKS = getter(entry, "isBlocks", Boolean::class.java)
                FADE = getter(entry, "getFade", Boolean::class.java)
                BLOCK_SETTING = lookup.findStatic(manager, "getBlockSetting", MethodType.methodType(block)).asType(MethodType.methodType(Any::class.java))
                BLOCK_FADE = getter(block, "getFade", Boolean::class.java)
                val id = lookup.findVirtual(info, "getId", MethodType.methodType(particleType))
                BLOCKS_TYPE = id.invoke(vanilla.getField("BLOCKS").get(null))
                FOOTSTEP_TYPE = id.invoke(vanilla.getField("FOOTSTEP").get(null))
            } catch (t: Throwable) {
                throw ExceptionInInitializerError(t)
            }
        }
    }

    private object Oa {
        @JvmField val ENABLED: MethodHandle

        @JvmField val INSTANCE: MethodHandle

        @JvmField val FIXES: MethodHandle

        @JvmField val SMOOTH: MethodHandle

        @JvmField val SPRITES: MethodHandle

        @JvmField val SPRITES_ACCESSOR: Class<*>

        init {
            try {
                val lookup = MethodHandles.lookup()
                val config = Class.forName("${OA}config.OverflowAnimationsConfig")
                val fixes = Class.forName("${OA}config.category.FixesConfigCategory")
                SPRITES_ACCESSOR = Class.forName("${OA}mixins.v1.entity.particles.smooth.SpritesAccessor")
                ENABLED = lookup.findStatic(Class.forName("${OA}OverflowAnimations"), "isEnabled", MethodType.methodType(Boolean::class.java))
                INSTANCE = lookup.findStatic(config, "instance", MethodType.methodType(config)).asType(MethodType.methodType(Any::class.java))
                FIXES = lookup.findGetter(config, "fixes", fixes).asType(MethodType.methodType(Any::class.java, Any::class.java))
                SMOOTH = lookup.findGetter(fixes, "smoothParticles", Boolean::class.java).asType(MethodType.methodType(Boolean::class.java, Any::class.java))
                SPRITES = lookup.findVirtual(SPRITES_ACCESSOR, "overflowanimations\$sprites", MethodType.methodType(SpriteSet::class.java)).asType(MethodType.methodType(Any::class.java, Any::class.java))
            } catch (t: Throwable) {
                throw ExceptionInInitializerError(t)
            }
        }
    }

    private object Sodium {
        @JvmField val SHOULD_TICK: MethodHandle

        @JvmField val MARK_ACTIVE: MethodHandle

        @JvmField val SPRITE_UTIL: Any

        init {
            try {
                val util = Class.forName("net.caffeinemc.mods.sodium.api.texture.SpriteUtil")
                val sprite = TextureAtlasSprite::class.java
                val lookup = MethodHandles.lookup()
                SHOULD_TICK = MethodHandles.privateLookupIn(SingleQuadParticle::class.java, lookup).findGetter(SingleQuadParticle::class.java, "shouldTickSprite", Boolean::class.java)
                    .asType(MethodType.methodType(Boolean::class.java, Any::class.java))
                MARK_ACTIVE = lookup.findVirtual(util, "markSpriteActive", MethodType.methodType(Void.TYPE, sprite)).asType(MethodType.methodType(Void.TYPE, Any::class.java, Any::class.java))
                SPRITE_UTIL = util.getField("INSTANCE").get(null)
            } catch (t: Throwable) {
                throw ExceptionInInitializerError(t)
            }
        }
    }
}
//?}
