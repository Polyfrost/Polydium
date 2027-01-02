package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.renderpearl.api.pipeline.ShaderType
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTextureView
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.util.Optional
import java.util.OptionalDouble
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion
import net.minecraft.client.renderer.DynamicUniformStorage
import net.minecraft.resources.Identifier
import org.lwjgl.opengl.GL20
import org.polyfrost.polydium.compat.Mods
import org.polyfrost.polydium.vulkan.compat.RenderArea
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor

object ShineVulkan {
    @JvmField val LOADED: Boolean = Mods.loaded("shine")

    private val SHINE_3 = LOADED && !Mods.loadedBefore("shine", "3.0")

    private const val PROGRAM = 1
    internal const val MAX_LIGHTS = 64
    private const val COUNT = 0
    private const val POS_RADIUS = 1
    private const val COLOR = 2
    private const val BLOCK_SIZE = 16 + 2 * MAX_LIGHTS * 16
    private const val REGION_WIDTH = 128
    private const val REGION_HEIGHT = 64
    private const val REGION_LENGTH = 128

    private val TERRAIN_SHADER = Identifier.fromNamespaceAndPath("polydium", "sodium/block_layer_opaque")

    @JvmField internal var useMasks = false

    @JvmField internal var lightCount = 0

    @JvmField internal val posRadius = FloatArray(MAX_LIGHTS * 4)

    @JvmField internal val color = FloatArray(MAX_LIGHTS * 4)
    private var dirty = false

    private var storage: DynamicUniformStorage<Block>? = null
    private var slice: GpuBufferSlice? = null
    private val slices: MutableList<GpuBufferSlice> = ArrayList()
    private var nextSlice = 0

    @JvmStatic fun createRenderPass(device: VulkanDevice, target: RenderTarget): VulkanRenderPass {
        val bloom = Shine.call(Shine.SOURCE_TARGET) as RenderTarget?
        val rim = Shine.call(Shine.MASK_TARGET) as RenderTarget?
        val colorView = target.colorTextureView ?: error("The terrain target has no color texture")
        val bloomView = bloom?.colorTextureView
        val rimView = rim?.colorTextureView
        val depthView = target.depthTextureView
        val descriptor = RenderPassDescriptor.create { "Terrain" }.withColorAttachment(colorView, Optional.empty())
        if (bloomView != null) descriptor.withColorAttachment(bloomView)
        else descriptor.withUnusedColorAttachment()
        if (rimView != null) descriptor.withColorAttachment(rimView)
        else descriptor.withUnusedColorAttachment()
        if (depthView != null) descriptor.withDepthAttachment(depthView, OptionalDouble.empty())
        descriptor.withRenderArea(RenderArea(0, 0, colorView.getWidth(0), colorView.getHeight(0)))
        return device.createCommandEncoder().createRenderPass(descriptor).uncheckedCast<VulkanRenderPass>()
    }

    @JvmStatic fun beginPass() {
        useMasks = Shine.call(Shine.MASK_VIEW) != null && (Shine.call(Shine.HAS_CUSTOM_MASKS) as Boolean)
        Shine.run(Shine.SET_PROGRAM, PROGRAM)
        Shine.run(Shine.UPLOAD, PROGRAM)
        slices.clear()
        nextSlice = 0
        dirty = true
    }

    @JvmStatic fun prepareRegion(region: RenderRegion) {
        val x = region.originX
        val y = region.originY
        val z = region.originZ
        val shouldUpload = Shine.SHOULD_UPLOAD_REGION
        try {
            if (shouldUpload == null || shouldUpload.invokeExact(PROGRAM, x, y, z, REGION_WIDTH, REGION_HEIGHT, REGION_LENGTH) as Boolean) {
                Shine.UPLOAD_BOUNDS.invokeExact(PROGRAM, x.toDouble(), y.toDouble(), z.toDouble(),
                    (x + REGION_WIDTH).toDouble(), (y + REGION_HEIGHT).toDouble(), (z + REGION_LENGTH).toDouble())
            }
        } catch (t: Throwable) {
            throw IllegalStateException("Shine call failed", t)
        }

        var slice = slice
        if (dirty || slice == null) {
            val storage = storage ?: DynamicUniformStorage<Block>("Shine terrain UBO", BLOCK_SIZE, 64).also { storage = it }
            slice = storage.writeUniform(Block())
            this.slice = slice
            dirty = false
        }
        slices.add(slice)
    }

    @JvmStatic fun bindPass(pass: VulkanRenderPass, blockAtlas: GpuTextureView, blockSampler: GpuSampler) {
        val mask = Shine.call(Shine.MASK_VIEW) as GpuTextureView?
        pass.bindTexture("u_ShineMaskTex", mask ?: blockAtlas,
            if (mask != null) RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST) else blockSampler)
    }

    @JvmStatic fun bindRegion(pass: VulkanRenderPass) {
        pass.setUniform("ShineTerrain", slices[nextSlice++])
    }

    @JvmStatic fun endPass() {
        Shine.run(Shine.SET_PROGRAM, 0)
    }

    @JvmStatic fun endFrame() {
        storage?.endFrame()
    }

    private class Block : DynamicUniformStorage.DynamicUniform {
        override fun write(buffer: ByteBuffer) {
            val base = buffer.position()
            buffer.putInt(base, if (useMasks) 1 else 0)
            buffer.putInt(base + 4, lightCount)
            for (i in 0 until MAX_LIGHTS * 4) {
                buffer.putFloat(base + 16 + i * 4, posRadius[i])
                buffer.putFloat(base + 16 + MAX_LIGHTS * 16 + i * 4, color[i])
            }
        }
    }

    @JvmStatic fun glGetUniformLocation(program: Int, name: CharSequence): Int {
        if (!VulkanActive.active) return GL20.glGetUniformLocation(program, name)
        return when (name.toString()) {
            "u_ShineColoredLightCount" -> COUNT
            "u_ShineColoredLightPosRadius" -> POS_RADIUS
            "u_ShineColoredLightColor" -> COLOR
            else -> -1
        }
    }

    @JvmStatic fun glUniform1i(location: Int, value: Int) {
        if (!VulkanActive.active) {
            GL20.glUniform1i(location, value)
        } else if (location == COUNT) {
            lightCount = Math.min(value, MAX_LIGHTS)
            dirty = true
        }
    }

    @JvmStatic fun glUniform4fv(location: Int, value: FloatBuffer) {
        if (!VulkanActive.active) {
            GL20.glUniform4fv(location, value)
            return
        }
        val target = if (location == POS_RADIUS) posRadius else if (location == COLOR) color else null
        if (target != null) {
            value.get(value.position(), target, 0, Math.min(value.remaining(), target.size))
            dirty = true
        }
    }

    @JvmStatic fun attachmentGate(directStateAccess: Any): Any = if (VulkanActive.active) java.lang.Boolean.TRUE else directStateAccess

    @JvmStatic internal fun shader(id: Identifier, type: ShaderType, source: String?): String? {
        if (!LOADED || source == null) return source
        if (id.equals(VANILLA_TERRAIN_SHADER)) return vanillaTerrain(source)
        if (!id.equals(TERRAIN_SHADER)) return source
        return if (type == ShaderType.VERTEX) vertex(source) else fragment(source)
    }

    private val VANILLA_TERRAIN_SHADER = Identifier.withDefaultNamespace("core/terrain")

    @JvmStatic private fun vanillaTerrain(source: String): String {
        if (!source.contains("u_ShineColoredLightCount") && !source.contains("MaskSampler")) return source
        return source
            .replace("uniform int u_ShineColoredLightCount;", "const int u_ShineColoredLightCount = 0;")
            .replace("uniform vec4 u_ShineColoredLightPosRadius[64];", "vec4 u_ShineColoredLightPosRadius[64];")
            .replace("uniform vec4 u_ShineColoredLightColor[64];", "vec4 u_ShineColoredLightColor[64];")
    }

    private val BLOCK = """
            layout(std140) uniform ShineTerrain {
                int u_ShineUseMasks;
                int u_ShineColoredLightCount;
                vec4 u_ShineColoredLightPosRadius[64];
                vec4 u_ShineColoredLightColor[64];
            };
    """.trimIndent() + "\n"

    @JvmStatic private fun vertex(source: String): String {
        var shader = source.replace("\r\n", "\n")
        shader = replace(shader, "out vec2 v_TexCoord;", "out vec2 v_TexCoord;\nflat out uint v_Material;\nflat out uint v_ShineRimLightIncluded;")
        shader = replace(shader, "uniform sampler2D u_LightTex; // The light map texture sampler", """
                uniform sampler2D u_LightTex; // The light map texture sampler
        """.trimIndent() + "\n" + BLOCK + """

                vec3 shine_colored_light_tonemap(vec3 c) {
                    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
                    vec3 tc = c / (c + 1.0);
                    return mix(c / (l + 1.0), tc, tc);
                }

                vec4 shine_apply_colored_light(vec3 position, vec4 baseColor, vec2 lightUv) {
                    vec3 lightColor = vec3(0.0);
                    float blockLight = smoothstep(0.5 / 16.0, 20.5 / 16.0, clamp(lightUv.x, 0.0, 1.0));
                    if (u_ShineColoredLightCount <= 0 || blockLight <= 0.0) {
                        return baseColor;
                    }
                    float lightScale = blockLight * 3.5;
                    for (int i = 0; i < u_ShineColoredLightCount; ++i) {
                        vec4 posRadius = u_ShineColoredLightPosRadius[i];
                        vec4 colorIntensity = u_ShineColoredLightColor[i];
                        vec3 delta = posRadius.xyz - position;
                        float distSqr = dot(delta, delta);
                        float radiusSqr = posRadius.w * posRadius.w;
                        if (distSqr >= radiusSqr) {
                            continue;
                        }
                        float intensity = smoothstep(0.0, 1.0, 1.0 - sqrt(distSqr) * colorIntensity.a);
                        lightColor = max(lightColor, colorIntensity.rgb * intensity * lightScale);
                    }
                    if (dot(lightColor, vec3(1.0)) <= 0.0) {
                        return baseColor;
                    }
                    return vec4(baseColor.rgb + clamp(shine_colored_light_tonemap(lightColor), 0.0, 1.0), baseColor.a);
                }
        """.trimIndent() + "\n")
        if (SHINE_3) shader = replace(shader, "flat out uint v_Material;", "flat out uint v_Material;\nflat out float v_ShineCloudiness;\nflat out uint v_ShineBloomRadius;")
        return replace(shader, "v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);", if (SHINE_3) """
                    uint shineLightX = uint(round(_vert_tex_light_coord.x * 256.0));
                    uint shineLightY = uint(round(_vert_tex_light_coord.y * 256.0));
                    bool shineTranslucent = false;
                #ifdef ALPHA_CUTOUT
                    shineTranslucent = ALPHA_CUTOUT < 0.5;
                #endif
                    float shineAlpha = round(_vert_color.a * 255.0);
                    bool shineWater = shineTranslucent && (shineLightX & 2u) != 0u && shineAlpha >= 127.0;
                    bool shineFoamProfile = shineWater && ((shineLightX & 4u) | (shineLightY & 7u)) != 0u && (_material_params & 128u) != 0u;
                    v_ShineRimLightIncluded = shineLightX & 1u;
                    v_ShineBloomRadius = min(3u - (((shineLightX >> 3u) & 1u) | (((shineLightY >> 3u) & 1u) << 1u)), 2u);
                    v_Material = shineFoamProfile ? 0u : _material_params;
                    v_ShineCloudiness = shineWater && shineAlpha < 255.0 ? clamp((shineAlpha - 127.0) / 127.0, 0.0, 1.0) : 0.0;
                    vec2 shineLightCoord = vec2(float((shineLightX & 240u) + 8u), float((shineLightY & 240u) + 8u)) / vec2(256.0);
                    v_Color = vec4(_vert_color.rgb, shineTranslucent && !shineWater ? _vert_color.a : 1.0) * texture(u_LightTex, shineLightCoord);
                    v_Color = shine_apply_colored_light(position, v_Color, shineLightCoord);
        """.trimIndent() + "\n" else """
                    uint shineLightX = uint(round(_vert_tex_light_coord.x * 256.0));
                    uint shineLightY = uint(round(_vert_tex_light_coord.y * 256.0));
                    v_ShineRimLightIncluded = shineLightX & 1u;
                    vec2 shineLightCoord = vec2(float(shineLightX & 254u), float(shineLightY)) / vec2(256.0);
                    v_Color = _vert_color * texture(u_LightTex, shineLightCoord);
                    v_Color = shine_apply_colored_light(position, v_Color, shineLightCoord);
                    v_Material = _material_params;
        """.trimIndent() + "\n")
    }

    @JvmStatic private fun fragment(source: String): String {
        var shader = source.replace("\r\n", "\n")
        shader = replace(shader, "uniform sampler2D u_BlockTex; // The block texture", """
                uniform sampler2D u_BlockTex; // The block texture
                uniform sampler2D u_ShineMaskTex; // Shine runtime mask atlas
        """.trimIndent() + "\n" + BLOCK + """

                vec2 shine_nearest_uv(vec2 uv, vec2 pixelSize) {
                    vec2 du = dFdx(uv);
                    vec2 dv = dFdy(uv);
                    vec2 texelScreenSize = sqrt(du * du + dv * dv);
                    vec2 safeTexelScreenSize = max(texelScreenSize, vec2(1.0e-6));
                    vec2 uvTexelCoords = uv / pixelSize;
                    vec2 texelCenter = round(uvTexelCoords) - 0.5f;
                    vec2 texelOffset = uvTexelCoords - texelCenter;
                    texelOffset = (texelOffset - 0.5f) * pixelSize / safeTexelScreenSize + 0.5f;
                    texelOffset = clamp(texelOffset, 0.0f, 1.0f);
                    return (texelCenter + texelOffset) * pixelSize;
                }

                float shine_sample_mask(vec2 uv) {
                    ivec2 maskSize = textureSize(u_ShineMaskTex, 0);
                    ivec2 texel = ivec2(floor(uv * vec2(maskSize)));
                    texel = clamp(texel, ivec2(0), maskSize - ivec2(1));
                    return texelFetch(u_ShineMaskTex, texel, 0).r;
                }

                vec4 shine_sample_base_texel(sampler2D source, vec2 uv) {
                    ivec2 atlasSize = textureSize(source, 0);
                    ivec2 texel = ivec2(floor(uv * vec2(atlasSize)));
                    texel = clamp(texel, ivec2(0), atlasSize - ivec2(1));
                    return texelFetch(source, texel, 0);
                }
        """.trimIndent() + "\n")
        shader = replace(shader, "out vec4 fragColor; // The output fragment for the color framebuffer", """
                layout(location = 0) out vec4 fragColor; // The output fragment for the color framebuffer
                layout(location = 1) out vec4 bloomColor;
                layout(location = 2) out vec4 shineRimMaskColor;""".trimIndent())
        shader = replace(shader, "in float fadeFactor;", "in float fadeFactor;\nflat in uint v_Material;\nflat in uint v_ShineRimLightIncluded;")
        if (SHINE_3) {
            shader = replace(shader, "flat in uint v_Material;", "flat in uint v_Material;\nflat in float v_ShineCloudiness;\nflat in uint v_ShineBloomRadius;")
            shader = replace(shader, "    fragColor = _linearFog(color,", "    color.a = mix(color.a, 1.0, v_ShineCloudiness);\n    fragColor = _linearFog(color,")
        }
        shader = replace(shader, "void main() {", """
                float shine_decode_source_strength(uint packedMaterial) {
                    uint sourceCode = (packedMaterial >> 3u) & 0x1Fu;
                    if (sourceCode <= 20u) {
                        return float(sourceCode) * 0.05;
                    }
                    return 1.0 + float(sourceCode - 20u) * (4.0 / 11.0);
                }

                float shine_decode_rim_mask(uint packedMaterial) {
                    return ((packedMaterial >> 8u) & 1u) == 1u ? 1.0 : 0.0;
                }

                void main() {""".trimIndent())
        val bloomAlpha = "clamp((bloomStrength * maskValue) / 5.0, 0.0, 1.0)".let {
            if (SHINE_3) "(round($it * 63.0) + float(v_ShineBloomRadius * 64u)) / 255.0" else it
        }
        return replace(shader, "fragColor = _linearFog(color, v_FragDistance, u_FogColor, u_EnvironmentFog, u_RenderFog, fadeFactor);", """
                fragColor = _linearFog(color, v_FragDistance, u_FogColor, u_EnvironmentFog, u_RenderFog, fadeFactor);
                    shineRimMaskColor = vec4(float(v_ShineRimLightIncluded));
                    float maskValue = (u_ShineUseMasks == 0) ? 1.0 : shine_sample_mask(shine_nearest_uv(v_TexCoord, u_TexelSize));
                    float bloomStrength = shine_decode_source_strength(v_Material);
                    if (maskValue <= 0.5 || bloomStrength <= 1.0e-5) {
                        bloomColor = vec4(0.0);
                    } else {
                        float fogValue = max(1.0 - fadeFactor, total_fog_value(v_FragDistance.y, v_FragDistance.x, u_EnvironmentFog.x, u_EnvironmentFog.y, u_RenderFog.x, u_RenderFog.y));
                        float fogAttenuation = 1.0 - fogValue;
                        vec4 shineSource = shine_sample_base_texel(u_BlockTex, shine_nearest_uv(v_TexCoord, u_TexelSize)) * v_Color;
                #ifdef SSS_SATURATION
                        if (u_SaturationMultiplier < 0.0) applySaturation(shineSource);
                #endif
                        vec4 shineFoggedSource = _linearFog(shineSource, v_FragDistance, u_FogColor, u_EnvironmentFog, u_RenderFog, fadeFactor);
                #ifdef SSS_SATURATION
                        if (u_SaturationMultiplier >= 0.0) applySaturation(shineFoggedSource);
                #endif
                        bloomColor = vec4(shineFoggedSource.rgb * shineFoggedSource.a * fogAttenuation, $bloomAlpha);
                    }
        """.trimIndent() + "\n")
    }

    @JvmStatic private fun replace(shader: String, target: String, replacement: String): String {
        check(shader.contains(target)) { "Shine Vulkan terrain patch: missing '$target'" }
        return shader.replace(target, replacement)
    }

    private object Shine {
        @JvmField val SOURCE_TARGET: MethodHandle

        @JvmField val MASK_TARGET: MethodHandle

        @JvmField val MASK_VIEW: MethodHandle

        @JvmField val HAS_CUSTOM_MASKS: MethodHandle

        @JvmField val SET_PROGRAM: MethodHandle

        @JvmField val UPLOAD: MethodHandle

        @JvmField val SHOULD_UPLOAD_REGION: MethodHandle?

        @JvmField val UPLOAD_BOUNDS: MethodHandle

        init {
            try {
                val lookup = MethodHandles.publicLookup()
                SOURCE_TARGET = getter(lookup, "com.bloom.client.render.BloomSourceRenderer", "getSourceTarget", RenderTarget::class.java)
                MASK_TARGET = getter(lookup, "com.bloom.client.rimlight.render.RimLightMaskRenderer", "getMaskTarget", RenderTarget::class.java)
                MASK_VIEW = getter(lookup, "com.bloom.client.render.BloomMaskAtlas", "getMaskTextureView", GpuTextureView::class.java)
                HAS_CUSTOM_MASKS = getter(lookup, "com.bloom.client.config.BloomMaskConfig", "hasCustomMasks", Boolean::class.java)
                val lights = Class.forName("com.bloom.client.coloredlight.ColoredLightRenderer")
                SET_PROGRAM = lookup.findStatic(lights, "setCurrentSodiumProgramId", MethodType.methodType(Void.TYPE, Int::class.java))
                UPLOAD = lookup.findStatic(lights, "uploadSodiumUniforms", MethodType.methodType(Void.TYPE, Int::class.java))
                SHOULD_UPLOAD_REGION = try {
                    lookup.findStatic(lights, "shouldUploadSodiumUniformsForRegion",
                        MethodType.methodType(Boolean::class.java, Int::class.java, Int::class.java, Int::class.java, Int::class.java, Int::class.java, Int::class.java, Int::class.java))
                } catch (_: NoSuchMethodException) {
                    null
                }
                UPLOAD_BOUNDS = lookup.findStatic(lights, "uploadSodiumUniformsForBounds",
                    MethodType.methodType(Void.TYPE, Int::class.java, Double::class.java, Double::class.java, Double::class.java, Double::class.java, Double::class.java, Double::class.java))
            } catch (e: ReflectiveOperationException) {
                throw ExceptionInInitializerError(e)
            }
        }

        @JvmStatic private fun getter(lookup: MethodHandles.Lookup, owner: String, name: String, type: Class<*>): MethodHandle = lookup.findStatic(Class.forName(owner), name, MethodType.methodType(type)).asType(MethodType.methodType(Any::class.java))

        @JvmStatic fun call(handle: MethodHandle): Any? {
            try {
                return handle.invokeExact()
            } catch (t: Throwable) {
                throw IllegalStateException("Shine call failed", t)
            }
        }

        @JvmStatic fun run(handle: MethodHandle, value: Int) {
            try {
                handle.invokeExact(value)
            } catch (t: Throwable) {
                throw IllegalStateException("Shine call failed", t)
            }
        }
    }
}
