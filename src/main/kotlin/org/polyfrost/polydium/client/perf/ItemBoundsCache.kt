package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import java.util.function.Supplier
//? if >= 26.1 && < 26.4 {
/*import net.fabricmc.fabric.impl.client.renderer.LayerRenderStateExtension
*///?} else if < 26.1 {
/*import net.caffeinemc.mods.sodium.client.render.frapi.render.AccessLayerRenderState as SodiumLayerRenderState
import net.fabricmc.fabric.api.renderer.v1.render.FabricLayerRenderState
import net.fabricmc.fabric.impl.client.indigo.renderer.accessor.AccessLayerRenderState as IndigoLayerRenderState
import net.fabricmc.loader.api.FabricLoader
*///?}
import net.minecraft.client.renderer.item.ItemStackRenderState
//? if >= 26.1 {
import net.minecraft.client.resources.model.cuboid.ItemTransform
//?} else {
/*import net.minecraft.client.renderer.block.model.ItemTransform
*///?}
import net.minecraft.world.phys.AABB
import org.joml.Matrix4f
import org.joml.Vector3fc

object ItemBoundsCache {
    private const val MAX_ENTRIES = 4096
    private val BOUNDS: MutableMap<Key, AABB> = HashMap()
    private val PROBE = Key()
    //? if < 26.4
    //private var fabricBroken = false
    //? if < 26.1
    //private val SODIUM = FabricLoader.getInstance().isModLoaded("sodium")

    @Suppress("USELESS_IS_CHECK", "FunctionOnlyReturningConstant", "UnusedParameter") // only older versions have layers that need the check
    @JvmStatic fun isPlainLayer(layer: ItemStackRenderState.LayerRenderState): Boolean {
        //? if >= 26.4 {
        return true
        //?} else {
        /*if (fabricBroken) {
            return false
        }
        try {
            //? if >= 26.1 {
            val extension = (layer) as? LayerRenderStateExtension
            if (extension == null) {
                return true
            }
            val mesh = extension.fabric_getMutableMesh()
            return mesh == null || mesh.size() == 0
            //?} else {
            val indigo = layer as? IndigoLayerRenderState
            val sodium = if (SODIUM) layer as? SodiumLayerRenderState else null
            val mesh = when {
                indigo != null -> indigo.fabric_getMutableMesh()
                sodium != null -> sodium.fabric_getMutableMesh()
                else -> return layer !is FabricLayerRenderState
            }
            return mesh == null || mesh.size() == 0
            //?}
        } catch (ignored: LinkageError) {
            fabricBroken = true
            return false
        }
        *///?}
    }

    @JvmStatic fun find(extents: Supplier<Array<Vector3fc>>, itemTransform: ItemTransform, leftHand: Boolean, localTransform: Matrix4f): AABB? {
        PROBE.set(extents, itemTransform, leftHand, localTransform)
        return BOUNDS[PROBE]
    }

    @JvmStatic fun store(bounds: AABB, extents: Supplier<Array<Vector3fc>>, itemTransform: ItemTransform, leftHand: Boolean, localTransform: Matrix4f) {
        if (BOUNDS.size >= MAX_ENTRIES) {
            BOUNDS.clear()
        }
        val key = Key()
        key.set(extents, itemTransform, leftHand, localTransform)
        BOUNDS.put(key, bounds)
    }

    private class Key {
        private val transform = FloatArray(16)
        private var extents: Supplier<Array<Vector3fc>>? = null
        private var itemTransform: ItemTransform? = null
        private var leftHand = false
        private var hash = 0

        fun set(extents: Supplier<Array<Vector3fc>>, itemTransform: ItemTransform, leftHand: Boolean, localTransform: Matrix4f) {
            this.extents = extents
            this.itemTransform = itemTransform
            this.leftHand = leftHand
            localTransform.get(this.transform)
            var value = System.identityHashCode(extents)
            value = 31 * value + System.identityHashCode(itemTransform)
            value = 31 * value + java.lang.Boolean.hashCode(leftHand)
            for (element in this.transform) {
                value = 31 * value + element.toRawBits()
            }
            this.hash = value
        }

        override fun equals(other: Any?): Boolean {
            if (other !is Key || this.extents !== other.extents || this.itemTransform !== other.itemTransform || this.leftHand != other.leftHand) {
                return false
            }
            for (i in 0 until 16) {
                if (this.transform[i].toRawBits() != other.transform[i].toRawBits()) {
                    return false
                }
            }
            return true
        }

        override fun hashCode(): Int = this.hash
    }
}
//?}
