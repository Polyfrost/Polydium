package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import java.util.AbstractList
import java.util.Arrays
import java.util.RandomAccess
import net.minecraft.client.renderer.rendertype.PreparedRenderType
//? if >= 26.3 {
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.renderpearl.util.TextureViewAndSampler
//?}

class TextureList(private val textures: Array<PreparedRenderType.Texture>) : AbstractList<PreparedRenderType.Texture>(), RandomAccess {
    private val hash: Int

    //? if >= 26.3 {
    private val bindings: Array<TextureViewAndSampler>
    //?}

    init {
        this.hash = Arrays.hashCode(textures)
        //? if >= 26.3 {
        this.bindings = Array(textures.size) { TextureViewAndSampler(textures[it].textureView(), textures[it].sampler()) }
        //?}
    }

    //? if >= 26.3 {
    fun binding(name: String, view: GpuTextureView, sampler: GpuSampler): TextureViewAndSampler? {
        val textures = this.textures
        for (index in textures.indices) {
            val texture = textures[index]
            if (texture.name() === name && texture.textureView() === view && texture.sampler() === sampler) {
                return this.bindings[index]
            }
        }
        return null
    }

    fun interface Binder {
        fun `polydium$bindTexture`(name: String, binding: TextureViewAndSampler): Boolean
    }
    //?}

    override fun get(index: Int): PreparedRenderType.Texture = this.textures[index]

    override val size: Int get() {
        return this.textures.size
    }

    override fun hashCode(): Int = this.hash

    override fun equals(other: Any?): Boolean {
        if (other === this)
            return true

        if (other is TextureList)
            return other.hash == this.hash && Arrays.equals(this.textures, other.textures)

        return super.equals(other)
    }
}
//?}
