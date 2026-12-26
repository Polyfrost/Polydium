package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.mojang.blaze3d.vertex.CompactVectorArray
//?} else {
/*import org.joml.Vector3f
*///?}

fun interface SharedQuadSorter {
    fun `polydium$sortShared`(centroids: /*? if >= 1.21.10 {*/CompactVectorArray/*?} else {*//*Array<Vector3f>*//*?}*/): IntArray
}
