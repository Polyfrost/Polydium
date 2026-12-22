package org.polyfrost.polydium.vulkan.compat

import org.polyfrost.polydium.vulkan.compat.GpuFormat
import com.mojang.blaze3d.shaders.UniformType

class BindGroupLayout private constructor(private val samplers: List<String>, private val uniforms: List<UniformDescription>) {
    fun getSamplers(): List<String> = this.samplers

    fun getUniforms(): List<UniformDescription> = this.uniforms

    class Builder {
        private val samplers: MutableList<String> = ArrayList()
        private val uniforms: MutableList<UniformDescription> = ArrayList()

        fun withSampler(sampler: String): Builder {
            this.samplers.add(sampler)
            return this
        }

        fun withUniform(name: String, type: UniformType): Builder {
            if (type == UniformType.TEXEL_BUFFER) {
                throw IllegalArgumentException("Cannot use texel buffer without specifying texture format")
            } else {
                this.uniforms.add(UniformDescription(name, type))
                return this
            }
        }

        fun withUniform(name: String, type: UniformType, format: GpuFormat): Builder {
            if (type != UniformType.TEXEL_BUFFER) {
                throw IllegalArgumentException("Only texel buffer can specify texture format")
            } else {
                this.uniforms.add(UniformDescription(name, format))
                return this
            }
        }

        fun build(): BindGroupLayout = BindGroupLayout(java.util.List.copyOf(this.samplers), java.util.List.copyOf(this.uniforms))
    }

    @JvmRecord data class UniformDescription(val name: String, val type: UniformType, val gpuFormat: GpuFormat?) {
        constructor(name: String, type: UniformType) : this(name, type, null) {
            if (type == UniformType.TEXEL_BUFFER) {
                throw IllegalArgumentException("Texel buffer needs a texture format")
            }
        }

        constructor(name: String, gpuFormat: GpuFormat) : this(name, UniformType.TEXEL_BUFFER, gpuFormat) {
        }
    }

    companion object {
        @JvmStatic fun builder(): Builder = Builder()

        @JvmStatic fun flattenSamplers(bindGroupLayouts: List<BindGroupLayout>): List<String> {
            val flattened = ArrayList<String>()

            for (bindGroupLayout in bindGroupLayouts) {
                flattened.addAll(bindGroupLayout.getSamplers())
            }

            return flattened
        }

        @JvmStatic fun flattenUniforms(bindGroupLayouts: List<BindGroupLayout>): List<UniformDescription> {
            val flattened = ArrayList<UniformDescription>()

            for (bindGroupLayout in bindGroupLayouts) {
                flattened.addAll(bindGroupLayout.getUniforms())
            }

            return flattened
        }

        @JvmStatic fun ensureCompatible(bindGroupLayouts: List<BindGroupLayout>) {
            val names = HashSet<String>()

            for (layoutIndex in bindGroupLayouts.indices) {
                val bindGroupLayout = bindGroupLayouts[layoutIndex]

                for (uniform in bindGroupLayout.getUniforms()) {
                    if (!names.add(uniform.name)) {
                        throw IllegalArgumentException("Duplicate bind name '${uniform.name}' in bind group layout $layoutIndex")
                    }
                }

                for (sampler in bindGroupLayout.getSamplers()) {
                    if (!names.add(sampler)) {
                        throw IllegalArgumentException("Duplicate bind name '$sampler' in bind group layout $layoutIndex")
                    }
                }
            }
        }
    }
}
