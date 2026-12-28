package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.vertex.PoseStack
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import net.minecraft.client.model.geom.ModelPart
import org.joml.Matrix4fc
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

// On 3D Skin Layers' meshes. A player's meshes are its own, so the first of them can hold the model built from them all.
interface SkinLayerModelCache {
    fun `polydium$instancedModel`(): InstancedModel? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setInstancedModel`(model: InstancedModel) {
        throw UnsupportedOperationException()
    }
}

// Drawn in place of a part's cubes and children
internal interface PartMesh {
    // As SkinLayerMeshes.QUAD_FLOATS describes, or null if it has to draw itself
    fun polygons(mesh: Any): FloatArray?

    // From the mesh to its part, or null to hide it. Valid until the next call.
    fun transform(part: ModelPart, mesh: Any): Matrix4fc?
}

// 3D Skin Layers swaps a player's outer layer for meshes made from the skin's pixels, each time the model is posed
internal object SkinLayerModels : PartMesh {
    @JvmField val LOADED: Boolean = Mods.loaded("skinlayers3d")

    // either all of them are null or none is
    private val MESH: MethodHandle?
    private val OFFSET: MethodHandle?
    private val APPLY: MethodHandle?
    private val VISIBLE: MethodHandle?
    private val POSE: MethodHandle?
    private val CHILDREN: MethodHandle?

    private val SCRATCH = PoseStack()

    init {
        var handles = arrayOfNulls<MethodHandle>(6)
        if (LOADED) {
            try {
                handles = find()
            } catch (e: ReflectiveOperationException) {
                warn(e)
            } catch (e: RuntimeException) {
                warn(e)
            } catch (e: LinkageError) {
                warn(e)
            }
        }
        MESH = handles[0]
        OFFSET = handles[1]
        APPLY = handles[2]
        VISIBLE = handles[3]
        POSE = handles[4]
        CHILDREN = handles[5]
    }

    @JvmField val SUPPORTED: Boolean = MESH != null

    private fun find(): Array<MethodHandle?> {
        val lookup = MethodHandles.lookup()
        val loader = SkinLayerModels::class.java.classLoader
        val root = "dev.tr7zw.skinlayers."
        val injector = Class.forName("${root}accessor.ModelPartInjector", false, loader)
        val mesh = Class.forName("${root}api.Mesh", false, loader)
        val provider = Class.forName("${root}api.OffsetProvider", false, loader)
        val part = Class.forName("${root}render.CustomizableModelPart", false, loader)
        check(SkinLayerModelCache::class.java.isAssignableFrom(part)) { "the mesh class was not changed" }
        val any = Any::class.java
        val void = Void.TYPE
        val bool = Boolean::class.javaPrimitiveType
        val stack = PoseStack::class.java
        val children = part.getDeclaredField("children").apply { isAccessible = true }
        return arrayOf(
            lookup.findVirtual(injector, "getInjectedMesh", MethodType.methodType(mesh)).asType(MethodType.methodType(any, any)),
            lookup.findVirtual(injector, "getOffsetProvider", MethodType.methodType(provider)).asType(MethodType.methodType(any, any)),
            lookup.findVirtual(provider, "applyOffset", MethodType.methodType(void, stack, mesh)).asType(MethodType.methodType(any, any, stack, any)),
            lookup.findVirtual(part, "isVisible", MethodType.methodType(bool)).asType(MethodType.methodType(bool, any)),
            lookup.findVirtual(part, "translateAndRotate", MethodType.methodType(void, stack)).asType(MethodType.methodType(any, any, stack)),
            lookup.unreflectGetter(children).asType(MethodType.methodType(Map::class.java, any)),
        )
    }

    private fun warn(e: Throwable) = LoggerFactory.getLogger("polydium/perf").warn("Cannot read 3D Skin Layers' meshes, so players are not drawn from GPU meshes: {}", e.toString())

    fun mesh(part: ModelPart): Any? {
        val injector: Any = part
        return MESH.uncheckedCast<MethodHandle>().invokeExact(injector)
    }

    private fun children(mesh: Any): Map<*, *> = CHILDREN.uncheckedCast<MethodHandle>().invokeExact(mesh) as Map<*, *>

    override fun polygons(mesh: Any): FloatArray? {
        if (mesh !is SkinLayerModelCache || SkinLayerMeshes.cubes(mesh).isNotEmpty() || children(mesh).isNotEmpty()) {
            return null
        }
        return SkinLayerMeshes.polygons(mesh)
    }

    override fun transform(part: ModelPart, mesh: Any): Matrix4fc? {
        if (!(VISIBLE.uncheckedCast<MethodHandle>().invokeExact(mesh) as Boolean)) {
            return null
        }
        val injector: Any = part
        val provider = OFFSET.uncheckedCast<MethodHandle>().invokeExact(injector)
        SCRATCH.last().setIdentity()
        APPLY.uncheckedCast<MethodHandle>().invokeExact(provider, SCRATCH, mesh)
        POSE.uncheckedCast<MethodHandle>().invokeExact(mesh, SCRATCH)
        return SCRATCH.last().pose()
    }
}
//?}
