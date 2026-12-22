//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.renderpearl.api.textures.FilterMode
//? if >= 26.1 {
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.renderpearl.api.pipeline.DepthStencilState
//?} else
/*import com.mojang.blaze3d.platform.DepthTestFunction*/
//? if >= 26.2 {
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.pipeline.BindGroupLayout
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
//?} else {
/*import com.mojang.blaze3d.textures.TextureFormat
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import java.util.OptionalInt
*///?}
//? if >= 26.3 {
import com.mojang.renderpearl.api.pipeline.UniformType
import com.mojang.renderpearl.backend.opengl.GlTexture
//?} else
/*import com.mojang.blaze3d.opengl.GlTexture*/
//? if >= 26.4
import net.minecraft.client.renderer.RenderPassLayouts
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
//? if >= 1.21.11 && < 26.2
/*import org.polyfrost.polydium.vulkan.VulkanActive*/

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.Optional
import java.util.OptionalDouble

object DhLodDepth {
    @JvmField val LOADED: Boolean = FabricLoader.getInstance().isModLoaded("distanthorizons")
    private const val BLAZE_HOOK = "polydium\$dhBlazeLodsApplied"
    private const val GL_HOOK = "polydium\$dhGlLodsApplied"
    private const val GL_FADE_HOOK = "polydium\$dhGlFadeSource"
    private const val SAMPLER = "DhDepthSampler"
    private const val REVERSED_GROUND = "(mcFragmentDepth > 0)"
    private const val GROUND = "(mcFragmentDepth < 1.0)"

    //? if >= 26.3 {
    private val PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/dh_lod_depth"))
        .withBindGroupLayout(BindGroupLayout.builder().withUniform(SAMPLER, UniformType.COMBINED_IMAGE_SAMPLER).build())
        .withCull(false)
        .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/dh_lod_depth"))
        .withShaderDefine("REVERSED_DEPTH")
        //? if >= 26.4 {
        .withColorTargetState(ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE))
        //?} else
        //.withColorTargetState(ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), ColorTargetState.WRITE_NONE))
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, true))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .build()
    //?} else if >= 26.2 {
    /*private val PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/dh_lod_depth"))
        .withBindGroupLayout(BindGroupLayout.builder().withSampler(SAMPLER).build())
        .withCull(false)
        .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth_gl"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/dh_lod_depth_gl"))
        .withShaderDefine("REVERSED_DEPTH")
        .withColorTargetState(ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), ColorTargetState.WRITE_NONE))
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, true))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .build()
    *///?} else {
    /*private val PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/dh_lod_depth"))
        .withSampler(SAMPLER)
        .withCull(false)
        .withVertexShader(Identifier.fromNamespaceAndPath("polydium", "core/occlusion_depth_gl"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("polydium", "core/dh_lod_depth_gl"))
        .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
        /^? if >= 26.1 {^/
        .withColorTargetState(ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE))
        .withDepthStencilState(DepthStencilState(CompareOp.LESS_THAN, true))
        /^?} else {^/
        /^.withColorWrite(false)
        .withDepthWrite(true)
        .withDepthTestFunction(DepthTestFunction.LESS_DEPTH_TEST)
        ^//^?}^/
        .build()
    *///?}

    // the rest are null exactly when RENDER_PROXY is, which ready() checks before anything uses them
    private val RENDER_PROXY: MethodHandle?
    private val ENGINE: MethodHandle?
    private val BLAZE_DEPTH: MethodHandle?
    private val GL_DEPTH: MethodHandle?
    private val SUCCESS: MethodHandle?
    private val PAYLOAD: MethodHandle?
    private val WRAPPED: MethodHandle?

    init {
        val handles = if (LOADED) resolve() else null
        RENDER_PROXY = handles?.get(0)
        ENGINE = handles?.get(1)
        BLAZE_DEPTH = handles?.get(2)
        GL_DEPTH = handles?.get(3)
        SUCCESS = handles?.get(4)
        PAYLOAD = handles?.get(5)
        WRAPPED = handles?.get(6)
    }

    private var applied = false

    @Volatile private var fadeUnpatched = false
    private var glId = -1
    private var glTexture: GpuTexture? = null
    private var glTextureView: GpuTextureView? = null

    @JvmStatic private fun resolve(): Array<MethodHandle>? {
        try {
            val loader = DhLodDepth::class.java.classLoader
            val delayed = Class.forName("com.seibel.distanthorizons.api.DhApi\$Delayed", false, loader)
            val proxy = Class.forName("com.seibel.distanthorizons.api.interfaces.render.IDhApiRenderProxy", false, loader)
            val result = Class.forName("com.seibel.distanthorizons.api.objects.DhApiResult", false, loader)
            val unsafe = Class.forName("com.seibel.distanthorizons.api.interfaces.IDhApiUnsafeWrapper", false, loader)
            val lookup = MethodHandles.publicLookup()
            return arrayOf(
                lookup.findStaticGetter(delayed, "renderProxy", proxy),
                lookup.unreflect(proxy.getMethod("getRenderingEngine")),
                lookup.unreflect(proxy.getMethod("getDhDepthTextureBlazeWrapper")),
                lookup.unreflect(proxy.getMethod("getDhDepthTextureGlId")),
                lookup.findGetter(result, "success", Boolean::class.java),
                lookup.findGetter(result, "payload", Any::class.java),
                lookup.findVirtual(unsafe, "getWrappedMcObject", MethodType.methodType(Any::class.java))
            )
        } catch (ignored: ReflectiveOperationException) {
            return null
        } catch (ignored: LinkageError) {
            return null
        }
    }

    @JvmStatic fun ready(): Boolean {
        if (!LOADED) {
            return true
        }
        if (RENDER_PROXY == null || fadeUnpatched) {
            return false
        }
        val engine = engine()
        if ("BLAZE_3D" == engine) {
            return PolydiumMixinPlugin.farSkyHooked(BLAZE_HOOK)
        }
        //? if >= 26.2 {
        val gl = "OpenGL" == RenderSystem.getDevice().deviceInfo.backendName()
        //?} else {
        /*val gl = !VulkanActive.active
        *///?}
        return "OPEN_GL" == engine && gl && PolydiumMixinPlugin.farSkyHooked(GL_HOOK, GL_FADE_HOOK)
    }

    @JvmStatic fun patchFade(id: String, source: String): String {
        if (!LOADED || (!id.endsWith("fade/blaze/vanilla_fade.fsh") && !id.endsWith("fade/gl/vanilla_fade.frag"))) {
            return source
        }
        if (!source.contains(REVERSED_GROUND) || !source.contains(GROUND)) {
            fadeUnpatched = true
            return source
        }
        return source.replace(REVERSED_GROUND, "(mcFragmentDepth > 5e-6)").replace(GROUND, "(mcFragmentDepth < 1.0 - 5e-6)")
    }

    @JvmStatic private fun engine(): String? {
        try {
            val proxy = RENDER_PROXY.uncheckedCast<MethodHandle>().invoke()
            return if (proxy == null) null else (ENGINE.uncheckedCast<MethodHandle>().invoke(proxy) as Enum<*>).name
        } catch (ignored: Throwable) {
            return null
        }
    }

    @JvmStatic fun skyDeferred() {
        applied = false
    }

    @JvmStatic fun lodsApplied() {
        applied = true
    }

    //? if >= 26.3 {
    @JvmStatic fun fill(host: RenderPass?) {
    //?} else
    //@JvmStatic fun fill() {
        if (!applied) {
            return
        }
        applied = false
        val main = /*? if >= 26.2 {*/Minecraft.getInstance().gameRenderer.mainRenderTarget()/*?} else {*//*Minecraft.getInstance().mainRenderTarget*//*?}*/
        val depth = depthView(main)
        if (depth == null) {
            return
        }
        //? if >= 26.3 {
        if (host != null) {
            draw(host, depth)
            return
        }
        //?}
        val color = main.colorTextureView ?: return
        //? if >= 26.4 {
        val pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Polydium DH LOD depth" }, RenderPassLayouts.COLOR_DEPTH, color, Optional.empty(), main.depthTextureView, OptionalDouble.empty())
        //?} else {
        /*val pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Polydium DH LOD depth" }, color, /^? if >= 26.2 {^/Optional.empty()/^?} else {^//^OptionalInt.empty()^//^?}^/, main.depthTextureView, OptionalDouble.empty())
        *///?}
        try {
            draw(pass, depth)
        } finally {
            pass.close()
        }
    }

    @JvmStatic private fun draw(pass: RenderPass, depth: GpuTextureView) {
        //? if >= 26.4 {
        pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()))
        //?} else if >= 26.3
        //pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE))
        //? if >= 26.3 {
        pass.setUniform(SAMPLER, depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
        pass.draw(3, 1, 0, 0)
        //?} else if >= 26.2 {
        /*pass.setPipeline(PIPELINE)
        pass.bindTexture(SAMPLER, depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
        pass.draw(3, 1, 0, 0)
        *///?} else {
        /*pass.setPipeline(PIPELINE)
        pass.bindTexture(SAMPLER, depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
        pass.draw(0, 3)
        *///?}
    }

    @JvmStatic private fun depthView(main: RenderTarget): GpuTextureView? {
        try {
            val proxy = RENDER_PROXY.uncheckedCast<MethodHandle>().invoke()
            if (proxy == null) {
                return null
            }
            val engine = (ENGINE.uncheckedCast<MethodHandle>().invoke(proxy) as Enum<*>).name
            if ("BLAZE_3D" == engine) {
                val result = BLAZE_DEPTH.uncheckedCast<MethodHandle>().invoke(proxy)
                if (!(SUCCESS.uncheckedCast<MethodHandle>().invoke(result) as Boolean)) {
                    return null
                }
                return (WRAPPED.uncheckedCast<MethodHandle>().invoke(PAYLOAD.uncheckedCast<MethodHandle>().invoke(result)) as Array<*>)[1] as? GpuTextureView
            }
            if ("OPEN_GL" == engine) {
                val result = GL_DEPTH.uncheckedCast<MethodHandle>().invoke(proxy)
                return if (SUCCESS.uncheckedCast<MethodHandle>().invoke(result) as Boolean) glView(PAYLOAD.uncheckedCast<MethodHandle>().invoke(result) as Int, main) else null
            }
            return null
        } catch (ignored: Throwable) {
            return null
        }
    }

    //? if >= 26.2 {
    // GlTexture only uses its device and framebuffer cache in close, which glView overrides
    @Suppress("UNCHECKED_CAST") // null stands in for both
    @JvmStatic private fun <T> absent(): T = null as T
    //?}

    @JvmStatic private fun glView(id: Int, main: RenderTarget): GpuTextureView? {
        val width = main.width
        val height = main.height
        val current = glTexture
        if (id != glId || current == null || current.getWidth(0) != width || current.getHeight(0) != height) {
            glTextureView?.close()
            @Suppress("INFERRED_INVISIBLE_RETURN_TYPE_WARNING") // only a null of that type is passed
            //? if >= 26.4 {
            val texture = object : GlTexture(absent(), GpuTexture.USAGE_TEXTURE_BINDING, "Distant Horizons depth", GpuFormat.D32_FLOAT, width, height, 1, 1, id, absent()) {
            //?} else if >= 26.2 {
            /*val texture = object : GlTexture(GpuTexture.USAGE_TEXTURE_BINDING, "Distant Horizons depth", GpuFormat.D32_FLOAT, width, height, 1, 1, id, absent()) {
            *///?} else
            /*val texture = object : GlTexture(GpuTexture.USAGE_TEXTURE_BINDING, "Distant Horizons depth", TextureFormat.DEPTH32, width, height, 1, 1, id) {*/
                override fun close() {
                }
            }
            glTexture = texture
            glTextureView = RenderSystem.getDevice().createTextureView(texture)
            glId = id
        }
        return glTextureView
    }
}
//?}
