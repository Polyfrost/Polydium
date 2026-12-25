package org.polyfrost.polydium.client.perf

//? if sodium {
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap
import net.caffeinemc.mods.sodium.client.render.immediate.model.ModelCuboid
import net.minecraft.client.model.geom.ModelPart
import org.polyfrost.polydium.compat.Mods

import java.lang.invoke.MethodHandles
import java.lang.invoke.VarHandle
import java.util.Collections
import java.util.WeakHashMap

object SodiumModelParts {
    // CUBOIDS and CHILD_ARRAYS tell callers whether the first three were found
    private val CUBOID: VarHandle? = find(ModelPart.Cube::class.java, "sodium\$cuboid", ModelCuboid::class.java)
    private val VALUES: VarHandle? = find(Object2ObjectArrayMap::class.java, "value", Array<Any>::class.java)
    private val SIZE: VarHandle? = find(Object2ObjectArrayMap::class.java, "size", Int::class.java)

    // skinlayers3d draws its 3D skin meshes from the part's own render(), so parts holding one must keep going through it.
    private val INJECTED_MESH: VarHandle? = findOptional(ModelPart::class.java, "injectedMesh", "dev.tr7zw.skinlayers.api.Mesh")

    @JvmField val CUBOIDS: Boolean = CUBOID != null

    @JvmField val CHILD_ARRAYS: Boolean = VALUES != null && SIZE != null

    @JvmField val CRYSTAL_GLOW: Boolean = Mods.loaded("crystalglow")

    private val FULL_RENDER: MutableSet<ModelPart> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    @JvmStatic fun cuboid(cube: ModelPart.Cube): ModelCuboid = CUBOID.uncheckedCast<VarHandle>().get(cube) as ModelCuboid

    @JvmStatic fun hasInjectedMesh(part: ModelPart): Boolean = INJECTED_MESH != null && INJECTED_MESH.get(part) != null

    @JvmStatic fun keepFullRender(part: ModelPart) {
        FULL_RENDER.add(part)
    }

    @JvmStatic fun needsFullRender(part: ModelPart): Boolean = hasInjectedMesh(part) || (CRYSTAL_GLOW && FULL_RENDER.contains(part))

    @JvmStatic fun values(map: Object2ObjectArrayMap<*, *>): Array<Any> = (VALUES.uncheckedCast<VarHandle>().get(map) as Array<*>).uncheckedCast()

    @JvmStatic fun size(map: Object2ObjectArrayMap<*, *>): Int = SIZE.uncheckedCast<VarHandle>().get(map) as Int

    @JvmStatic private fun findOptional(owner: Class<*>, name: String, type: String): VarHandle? {
        try {
            return find(owner, name, Class.forName(type, false, SodiumModelParts::class.java.classLoader))
        } catch (ignored: Throwable) {
            return null
        }
    }

    @JvmStatic private fun find(owner: Class<*>, name: String, type: Class<*>): VarHandle? {
        try {
            return MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findVarHandle(owner, name, type)
        } catch (ignored: Throwable) {
            return null
        }
    }
}
//?}
