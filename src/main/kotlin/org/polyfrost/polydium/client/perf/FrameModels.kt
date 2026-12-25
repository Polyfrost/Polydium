package org.polyfrost.polydium.client.perf

//? if >= 26.1 {
import com.mojang.blaze3d.vertex.PoseStack
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.Arrays
import java.util.function.Function
//? if < 26.4
//import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.block.BlockModelRenderState
import net.minecraft.client.renderer.block.BlockModelResolver
import net.minecraft.client.renderer.block.BlockModelSet
import net.minecraft.client.renderer.block.dispatch.BlockStateModel
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.renderer.block.dispatch.SingleVariant
import net.minecraft.client.renderer.block.model.BlockModel
import net.minecraft.client.renderer.block.model.BlockStateModelWrapper
import net.minecraft.client.renderer.chunk.ChunkSectionLayer
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.texture.TextureAtlas
import net.minecraft.client.resources.model.BlockStateDefinitions
import net.minecraft.client.resources.model.SimpleModelWrapper
import net.minecraft.client.resources.model.geometry.QuadCollection
import net.minecraft.util.LightCoordsUtil
import net.minecraft.util.RandomSource
import org.joml.Matrix4f

object FrameModels {
    private const val VARIANTS = 4

    private val STATES = arrayOfNulls<BlockModelRenderState>(VARIANTS)
    private val SUBMISSIONS = arrayOfNulls<Submission>(VARIANTS)
    private val PREPARED = BooleanArray(VARIANTS)

    private var modelSet: BlockModelSet? = null

    @JvmStatic fun prepared(resolver: BlockModelResolver, glowing: Boolean, map: Boolean): BlockModelRenderState? {
        val current = Minecraft.getInstance().modelManager.blockModelSet

        if (current !== modelSet) {
            modelSet = current
            Arrays.fill(STATES, null)
            Arrays.fill(SUBMISSIONS, null)
            Arrays.fill(PREPARED, false)
        }

        val variant = (if (glowing) 2 else 0) or (if (map) 1 else 0)

        if (!PREPARED[variant]) {
            val state = prepare(resolver, current, glowing, map)
            STATES[variant] = state
            SUBMISSIONS[variant] = if (state == null) null else Submission.capture(state)
            PREPARED[variant] = true
        }

        return STATES[variant]
    }

    @JvmStatic fun isPrepared(state: BlockModelRenderState): Boolean {
        for (prepared in STATES) {
            if (prepared === state) {
                return true
            }
        }
        return false
    }

    @JvmStatic fun submission(state: BlockModelRenderState): Submission? {
        for (variant in 0 until VARIANTS) {
            if (STATES[variant] === state) {
                return SUBMISSIONS[variant]
            }
        }
        return null
    }

    @JvmStatic private fun prepare(resolver: BlockModelResolver, modelSet: BlockModelSet, glowing: Boolean, map: Boolean): BlockModelRenderState? {
        if (!isPlain(modelSet.get(BlockStateDefinitions.getItemFrameFakeState(glowing, map)))) {
            return null
        }

        val state = BlockModelRenderState()
        resolver.updateForItemFrame(state, glowing, map)
        return state
    }

    @JvmStatic private fun isPlain(model: BlockModel): Boolean {
        if (model.javaClass !== BlockStateModelWrapper::class.java) {
            return false
        }

        val wrapper = model as BlockStateModelWrapper
        val inner = wrapper.model
        if (!wrapper.tints.isEmpty() || inner.javaClass !== SingleVariant::class.java) {
            return false
        }

        val parts = ArrayList<BlockStateModelPart>(1)
        inner.collectParts(RandomSource.create(42L), parts)
        val part = parts.singleOrNull() as? SimpleModelWrapper
        return part != null && part.quads().javaClass === QuadCollection::class.java
    }

    @JvmStatic internal fun lightFor(state: BlockModelRenderState, lightCoords: Int): Int {
        //? if >= 26.2 {
        return LightCoordsUtil.max(lightCoords, state.blockLightCoords)
        //?} else
        //return lightCoords
    }

    //? if >= 26.4 {
    @JvmRecord data class Submission(val renderType: RenderType, val parts: List<BlockStateModelPart>, val tints: IntArray, val state: BlockModelRenderState) {
    //?} else {
    /*@JvmRecord data class Submission(val renderTypes: Function<ChunkSectionLayer, RenderType>, val translucent: Boolean, val parts: List<BlockStateModelPart>, val mesh: Mesh, val tints: IntArray, val state: BlockModelRenderState) {
    *///?}
        @Suppress("DEPRECATION") // the game still builds its own render types from this constant
        fun submit(poseStack: PoseStack, collector: SubmitNodeCollector, lightCoords: Int, overlayCoords: Int, outlineColor: Int): Boolean {
            //? if >= 26.4 {
            if (this.renderType !== RenderTypes.entitySolidZOffsetForward(TextureAtlas.LOCATION_BLOCKS)) {
                return false
            }
            collector.submitBlockModel(poseStack, this.renderType, this.parts, this.tints, lightFor(this.state, lightCoords), overlayCoords, outlineColor)
            //?} else {
            /*if (this.renderTypes.apply(ChunkSectionLayer.SOLID) !== RenderTypes.entitySolidZOffsetForward(TextureAtlas.LOCATION_BLOCKS)) {
                return false
            }
            collector.submitBlockModel(poseStack, this.renderTypes, this.translucent, this.parts, this.mesh, this.tints, lightFor(this.state, lightCoords), overlayCoords, outlineColor)
            *///?}
            return true
        }

        companion object {
            //? if >= 26.4 {
            internal const val SUBMIT_ARGUMENTS = 7
            //?} else
            //internal const val SUBMIT_ARGUMENTS = 9

            private val FIRST_LIGHT = LightCoordsUtil.pack(3, 11)
            private val SECOND_LIGHT = LightCoordsUtil.pack(14, 2)
            private const val FIRST_OVERLAY = 0x000A0003
            private const val SECOND_OVERLAY = 0x00050007
            private const val FIRST_OUTLINE = 0xFF123456.toInt()
            private const val SECOND_OUTLINE = 0

            @JvmStatic internal fun capture(state: BlockModelRenderState): Submission? {
                val first = record(state, FIRST_LIGHT, FIRST_OVERLAY, FIRST_OUTLINE)
                val second = record(state, SECOND_LIGHT, SECOND_OVERLAY, SECOND_OUTLINE)

                if (first == null || second == null || !first.sameAs(second)) {
                    return null
                }

                if (!first.passes(state, FIRST_LIGHT, FIRST_OVERLAY, FIRST_OUTLINE) || !second.passes(state, SECOND_LIGHT, SECOND_OVERLAY, SECOND_OUTLINE)) {
                    return null
                }

                //? if >= 26.4 {
                return Submission(first.renderType, first.parts, first.tints, state)
                //?} else
                //return Submission(first.renderTypes, first.translucent, first.parts, first.mesh, first.tints, state)
            }

            private fun record(state: BlockModelRenderState, lightCoords: Int, overlayCoords: Int, outlineColor: Int): Call? {
                val poseStack = PoseStack()
                val recorder = Recorder(poseStack)

                state.submitWithZOffset(poseStack, Proxy.newProxyInstance(SubmitNodeCollector::class.java.classLoader, arrayOf(SubmitNodeCollector::class.java), recorder) as SubmitNodeCollector, lightCoords, overlayCoords, outlineColor)

                return recorder.single()
            }
        }
    }

    //? if >= 26.4 {
    @JvmRecord private data class Call(val renderType: RenderType, val parts: List<BlockStateModelPart>, val tints: IntArray, val lightCoords: Int, val overlayCoords: Int, val outlineColor: Int) {
        fun sameAs(other: Call): Boolean = this.renderType === other.renderType && this.parts.equals(other.parts) && Arrays.equals(this.tints, other.tints)
    //?} else {
    /*@JvmRecord private data class Call(val renderTypes: Function<ChunkSectionLayer, RenderType>, val translucent: Boolean, val parts: List<BlockStateModelPart>, val mesh: Mesh, val tints: IntArray, val lightCoords: Int, val overlayCoords: Int, val outlineColor: Int) {
    fun sameAs(other: Call): Boolean {
    if (this.translucent != other.translucent || !this.parts.equals(other.parts) || !Arrays.equals(this.tints, other.tints)) {
    return false
    }

    for (layer in ChunkSectionLayer.values()) {
    if (this.renderTypes.apply(layer) !== other.renderTypes.apply(layer)) {
    return false
    }
    }

    return true
    }
    *///?}

        fun passes(state: BlockModelRenderState, lightCoords: Int, overlayCoords: Int, outlineColor: Int): Boolean = this.lightCoords == lightFor(state, lightCoords) && this.overlayCoords == overlayCoords && this.outlineColor == outlineColor
    }

    private class Recorder(private val poseStack: PoseStack) : InvocationHandler {
        private val pose = Matrix4f(poseStack.last().pose())
        private var call: Call? = null
        private var calls = 0

        @Suppress("UNCHECKED_CAST") // identity comparison on purpose; proxy arguments arrive untyped
        override fun invoke(proxy: Any, method: Method, args: Array<Any?>?): Any? {
            this.calls++

            if (method.name != "submitBlockModel" || args == null || args.size != Submission.SUBMIT_ARGUMENTS || args[0] !== this.poseStack || !this.poseStack.last().pose().equals(this.pose)) {
                return null
            }

            //? if >= 26.4 {
            if (args[1] == null) {
                return null
            }

            this.call = Call(args[1] as RenderType, args[2] as List<BlockStateModelPart>, args[3] as IntArray, args[4] as Int, args[5] as Int, args[6] as Int)
            //?} else {
            /*if (args[1] == null || args[4] == null) {
                return null
            }

            this.call = Call(args[1] as Function<ChunkSectionLayer, RenderType>, args[2] as Boolean, args[3] as List<BlockStateModelPart>, args[4].uncheckedCast<Mesh>(), args[5] as IntArray, args[6] as Int, args[7] as Int, args[8] as Int)
            *///?}

            return null
        }

        fun single(): Call? = if (this.calls == 1) this.call else null
    }
}
//?}
