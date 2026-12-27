package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.vulkan.compat.GpuFormat
import org.polyfrost.polydium.vulkan.compat.PrimitiveTopology
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.backend.opengl.GlConst
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import org.polyfrost.polydium.vulkan.compat.BlendFactor
import org.polyfrost.polydium.vulkan.compat.BlendOp
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.blaze3d.platform.PolygonMode
import org.polyfrost.polydium.vulkan.compat.GpuSurface
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.blaze3d.textures.TextureFormat
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
import org.lwjgl.opengl.GL33
import org.lwjgl.util.spvc.Spvc

object VulkanConst {
    @JvmStatic fun textureUsageToVk(usage: Int, format: GpuFormat): Int {
        var vkUsage = 0
        if ((usage and 8) != 0) {
            vkUsage = vkUsage or 2
            if (format.hasColorAspect()) {
                vkUsage = vkUsage or 16
            }

            if (format.hasDepthAspect()) {
                vkUsage = vkUsage or 32
            }
        }

        if ((usage and 4) != 0) {
            vkUsage = vkUsage or 4
        }

        if ((usage and 1) != 0) {
            vkUsage = vkUsage or 2
        }

        if ((usage and 2) != 0) {
            vkUsage = vkUsage or 1
        }

        return vkUsage
    }

    @JvmStatic fun bufferUsageToVk(usage: Int): Int {
        var result = 0
        if ((usage and 8) != 0) {
            result = result or 2
        }

        if ((usage and 16) != 0) {
            result = result or 1
        }

        if ((usage and 32) != 0) {
            result = result or 128
        }

        if ((usage and 64) != 0) {
            result = result or 64
        }

        if ((usage and 128) != 0) {
            result = result or 16
        }

        if ((usage and 256) != 0) {
            result = result or 4
        }

        if ((usage and 512) != 0) {
            result = result or 256
        }

        return result
    }

    @JvmStatic fun formatAspectMask(format: GpuFormat): Int {
        var aspectMask = 0
        if (format.hasColorAspect()) {
            aspectMask = aspectMask or 1
        }

        if (format.hasDepthAspect()) {
            aspectMask = aspectMask or 2
        }

        if (format.hasStencilAspect()) {
            aspectMask = aspectMask or 4
        }

        return aspectMask
    }

    @JvmStatic fun toVk(addressMode: AddressMode): Int {
        return when (addressMode) {
            AddressMode.REPEAT -> 0
            AddressMode.CLAMP_TO_EDGE -> 2
        }
    }

    @JvmStatic fun toVk(filter: FilterMode): Int {
        return when (filter) {
            FilterMode.NEAREST -> 0
            FilterMode.LINEAR -> 1
        }
    }

    @Suppress("REDUNDANT_ELSE_IN_WHEN") // mods add constants to the enum at runtime
    @JvmStatic fun toGpuFormat(format: TextureFormat): GpuFormat {
        return when (format) {
            TextureFormat.RGBA8 -> GpuFormat.RGBA8_UNORM

            TextureFormat.RED8 -> GpuFormat.R8_UNORM

            TextureFormat.RED8I -> GpuFormat.R8_SINT

            TextureFormat.DEPTH32 -> GpuFormat.D32_FLOAT

            // Mods extending TextureFormat (e.g. Flashback, Skyblocker) map it in GlConst for the OpenGL backend
            else -> fromGlInternalId(GlConst.toGlInternalId(format), format)
        }
    }

    // Inverse of GlConst.toGlInternalId(GpuFormat) on 26.2+
    @JvmStatic private fun fromGlInternalId(glInternalId: Int, format: TextureFormat): GpuFormat {
        return when (glInternalId) {
            GL33.GL_R8 -> GpuFormat.R8_UNORM
            GL33.GL_R8_SNORM -> GpuFormat.R8_SNORM
            GL33.GL_R16 -> GpuFormat.R16_UNORM
            GL33.GL_R16_SNORM -> GpuFormat.R16_SNORM
            GL33.GL_RG8 -> GpuFormat.RG8_UNORM
            GL33.GL_RG8_SNORM -> GpuFormat.RG8_SNORM
            GL33.GL_RG16 -> GpuFormat.RG16_UNORM
            GL33.GL_RG16_SNORM -> GpuFormat.RG16_SNORM
            GL33.GL_RGBA8 -> GpuFormat.RGBA8_UNORM
            GL33.GL_RGBA8_SNORM -> GpuFormat.RGBA8_SNORM
            GL33.GL_RGBA16 -> GpuFormat.RGBA16_UNORM
            GL33.GL_RGBA16_SNORM -> GpuFormat.RGBA16_SNORM
            GL33.GL_RGB10_A2 -> GpuFormat.RGB10A2_UNORM
            GL33.GL_R8UI -> GpuFormat.R8_UINT
            GL33.GL_R8I -> GpuFormat.R8_SINT
            GL33.GL_RG8UI -> GpuFormat.RG8_UINT
            GL33.GL_RG8I -> GpuFormat.RG8_SINT
            GL33.GL_RGBA8UI -> GpuFormat.RGBA8_UINT
            GL33.GL_RGBA8I -> GpuFormat.RGBA8_SINT
            GL33.GL_R16UI -> GpuFormat.R16_UINT
            GL33.GL_R16I -> GpuFormat.R16_SINT
            GL33.GL_RG16UI -> GpuFormat.RG16_UINT
            GL33.GL_RG16I -> GpuFormat.RG16_SINT
            GL33.GL_RGBA16UI -> GpuFormat.RGBA16_UINT
            GL33.GL_RGBA16I -> GpuFormat.RGBA16_SINT
            GL33.GL_R32UI -> GpuFormat.R32_UINT
            GL33.GL_R32I -> GpuFormat.R32_SINT
            GL33.GL_RG32UI -> GpuFormat.RG32_UINT
            GL33.GL_RG32I -> GpuFormat.RG32_SINT
            GL33.GL_RGB32UI -> GpuFormat.RGB32_UINT
            GL33.GL_RGB32I -> GpuFormat.RGB32_SINT
            GL33.GL_RGBA32UI -> GpuFormat.RGBA32_UINT
            GL33.GL_RGBA32I -> GpuFormat.RGBA32_SINT
            GL33.GL_R16F -> GpuFormat.R16_FLOAT
            GL33.GL_RG16F -> GpuFormat.RG16_FLOAT
            GL33.GL_RGBA16F -> GpuFormat.RGBA16_FLOAT
            GL33.GL_R32F -> GpuFormat.R32_FLOAT
            GL33.GL_RG32F -> GpuFormat.RG32_FLOAT
            GL33.GL_RGBA32F -> GpuFormat.RGBA32_FLOAT
            GL33.GL_RGB10_A2UI -> GpuFormat.RGB10A2_UINT
            GL33.GL_R11F_G11F_B10F -> GpuFormat.RG11B10_FLOAT
            GL33.GL_DEPTH_COMPONENT16 -> GpuFormat.D16_UNORM
            GL33.GL_DEPTH_COMPONENT32, GL33.GL_DEPTH_COMPONENT32F -> GpuFormat.D32_FLOAT
            GL33.GL_DEPTH32F_STENCIL8 -> GpuFormat.D32_FLOAT_S8_UINT
            GL33.GL_DEPTH24_STENCIL8 -> GpuFormat.D24_UNORM_S8_UINT
            GL33.GL_STENCIL_INDEX8 -> GpuFormat.S8_UINT
            else -> throw IllegalArgumentException("Unsupported texture format $format (GL internal format $glInternalId)")
        }
    }

    @JvmStatic fun toVk(format: GpuFormat): Int {
        return when (format) {
            GpuFormat.R8_UNORM -> 9
            GpuFormat.R8_SNORM -> 10
            GpuFormat.RG8_UNORM -> 16
            GpuFormat.RG8_SNORM -> 17
            GpuFormat.RGB8_UNORM -> 23
            GpuFormat.RGB8_SNORM -> 24
            GpuFormat.RGBA8_UNORM -> 37
            GpuFormat.RGBA8_SNORM -> 38
            GpuFormat.R16_UNORM -> 70
            GpuFormat.R16_SNORM -> 71
            GpuFormat.RG16_UNORM -> 77
            GpuFormat.RG16_SNORM -> 78
            GpuFormat.RGB16_UNORM -> 84
            GpuFormat.RGB16_SNORM -> 85
            GpuFormat.RGBA16_UNORM -> 91
            GpuFormat.RGBA16_SNORM -> 92
            GpuFormat.R8_UINT -> 13
            GpuFormat.R8_SINT -> 14
            GpuFormat.RG8_UINT -> 20
            GpuFormat.RG8_SINT -> 21
            GpuFormat.RGB8_UINT -> 27
            GpuFormat.RGB8_SINT -> 28
            GpuFormat.RGBA8_UINT -> 41
            GpuFormat.RGBA8_SINT -> 42
            GpuFormat.R16_UINT -> 74
            GpuFormat.R16_SINT -> 75
            GpuFormat.RG16_UINT -> 81
            GpuFormat.RG16_SINT -> 82
            GpuFormat.RGB16_UINT -> 88
            GpuFormat.RGB16_SINT -> 89
            GpuFormat.RGBA16_UINT -> 95
            GpuFormat.RGBA16_SINT -> 96
            GpuFormat.R32_UINT -> 98
            GpuFormat.R32_SINT -> 99
            GpuFormat.RG32_UINT -> 101
            GpuFormat.RG32_SINT -> 102
            GpuFormat.RGB32_UINT -> 104
            GpuFormat.RGB32_SINT -> 105
            GpuFormat.RGBA32_UINT -> 107
            GpuFormat.RGBA32_SINT -> 108
            GpuFormat.R16_FLOAT -> 76
            GpuFormat.RG16_FLOAT -> 83
            GpuFormat.RGB16_FLOAT -> 90
            GpuFormat.RGBA16_FLOAT -> 97
            GpuFormat.R32_FLOAT -> 100
            GpuFormat.RG32_FLOAT -> 103
            GpuFormat.RGB32_FLOAT -> 106
            GpuFormat.RGBA32_FLOAT -> 109
            GpuFormat.RGB10A2_UNORM -> 64
            GpuFormat.RGB10A2_UINT -> 68
            GpuFormat.RG11B10_FLOAT -> 122
            GpuFormat.D32_FLOAT -> 126
            GpuFormat.D32_FLOAT_S8_UINT -> 130
            GpuFormat.D24_UNORM_S8_UINT -> 129
            GpuFormat.D16_UNORM -> 124
            GpuFormat.S8_UINT -> 127
            GpuFormat.IRIS_RGB565_UNORM -> 4
            GpuFormat.IRIS_RGB5A1_UNORM -> 8
            GpuFormat.IRIS_RGBA4_UNORM -> 2
            GpuFormat.IRIS_RGB9E5_FLOAT -> 123
        }
    }

    @JvmStatic fun toVk(factor: BlendFactor): Int {
        return when (factor) {
            BlendFactor.CONSTANT_ALPHA -> 12
            BlendFactor.CONSTANT_COLOR -> 10
            BlendFactor.ONE_MINUS_CONSTANT_ALPHA -> 13
            BlendFactor.ONE_MINUS_CONSTANT_COLOR -> 11
            BlendFactor.DST_ALPHA -> 8
            BlendFactor.DST_COLOR -> 4
            BlendFactor.ONE -> 1
            BlendFactor.ONE_MINUS_DST_ALPHA -> 9
            BlendFactor.ONE_MINUS_DST_COLOR -> 5
            BlendFactor.ONE_MINUS_SRC_ALPHA -> 7
            BlendFactor.ONE_MINUS_SRC_COLOR -> 3
            BlendFactor.SRC_ALPHA -> 6
            BlendFactor.SRC_ALPHA_SATURATE -> 14
            BlendFactor.SRC_COLOR -> 2
            BlendFactor.ZERO -> 0
        }
    }

    @JvmStatic fun toVk(element: VertexFormatElement, shaderType: Int): Int {
        val n = element.count() - 1
        //? if >= 26.1 {
        val norm = element.normalized()
        //?} else {
        /*val norm = element.usage() == VertexFormatElement.Usage.NORMAL
          || element.usage() == VertexFormatElement.Usage.COLOR
        *///?}
        val unsignedIn = shaderType == Spvc.SPVC_BASETYPE_UINT8 || shaderType == Spvc.SPVC_BASETYPE_UINT16
            || shaderType == Spvc.SPVC_BASETYPE_UINT32
        val signedIn = shaderType == Spvc.SPVC_BASETYPE_INT8 || shaderType == Spvc.SPVC_BASETYPE_INT16
            || shaderType == Spvc.SPVC_BASETYPE_INT32
        if (!norm && (unsignedIn || signedIn) && element.type() != VertexFormatElement.Type.FLOAT) {
            return (when (element.type().size()) {
                1 -> if (unsignedIn) intArrayOf(13, 20, 27, 41) else intArrayOf(14, 21, 28, 42)
                2 -> if (unsignedIn) intArrayOf(74, 81, 88, 95) else intArrayOf(75, 82, 89, 96)
                else -> if (unsignedIn) intArrayOf(98, 101, 104, 107) else intArrayOf(99, 102, 105, 108)
            })[n]
        }
        return when (element.type()) {
            VertexFormatElement.Type.FLOAT -> intArrayOf(100, 103, 106, 109)[n]
            VertexFormatElement.Type.UBYTE -> (if (norm) intArrayOf(9, 16, 23, 37) else intArrayOf(13, 20, 27, 41))[n]
            VertexFormatElement.Type.BYTE -> (if (norm) intArrayOf(10, 17, 24, 38) else intArrayOf(14, 21, 28, 42))[n]
            VertexFormatElement.Type.USHORT -> (if (norm) intArrayOf(70, 77, 84, 91) else intArrayOf(74, 81, 88, 95))[n]
            VertexFormatElement.Type.SHORT -> (if (norm) intArrayOf(71, 78, 85, 92) else intArrayOf(75, 82, 89, 96))[n]
            VertexFormatElement.Type.UINT -> intArrayOf(98, 101, 104, 107)[n]
            VertexFormatElement.Type.INT -> intArrayOf(99, 102, 105, 108)[n]
        }
    }

    @JvmStatic fun toVk(blendOp: BlendOp): Int {
        return when (blendOp) {
            BlendOp.ADD -> 0
            BlendOp.SUBTRACT -> 1
            BlendOp.REVERSE_SUBTRACT -> 2
            BlendOp.MIN -> 3
            BlendOp.MAX -> 4
        }
    }

    @JvmStatic fun toVk(op: CompareOp): Int {
        return when (op) {
            CompareOp.ALWAYS_PASS -> 7
            CompareOp.LESS_THAN -> 1
            CompareOp.LESS_THAN_OR_EQUAL -> 3
            CompareOp.EQUAL -> 2
            CompareOp.NOT_EQUAL -> 5
            CompareOp.GREATER_THAN_OR_EQUAL -> 6
            CompareOp.GREATER_THAN -> 4
            CompareOp.NEVER_PASS -> 0
        }
    }

    @JvmStatic fun toVk(polygonMode: PolygonMode): Int {
        return when (polygonMode) {
            PolygonMode.FILL -> 0
            PolygonMode.WIREFRAME -> 1
        }
    }

    @JvmStatic fun toVk(primitiveTopology: VertexFormat.Mode): Int {
        return when (primitiveTopology) {
            VertexFormat.Mode.LINES -> 3
            VertexFormat.Mode.DEBUG_LINES -> 1
            VertexFormat.Mode.DEBUG_LINE_STRIP -> 2
            VertexFormat.Mode.POINTS -> 0
            VertexFormat.Mode.TRIANGLES -> 3
            VertexFormat.Mode.TRIANGLE_STRIP -> 4
            VertexFormat.Mode.TRIANGLE_FAN -> 5
            VertexFormat.Mode.QUADS -> 3
        }
    }

    @JvmStatic fun toVk(colorTargetState: ColorTargetState): Int {
        var result = 0
        if (colorTargetState.writeAlpha()) {
            result = result or 8
        }

        if (colorTargetState.writeRed()) {
            result = result or 1
        }

        if (colorTargetState.writeGreen()) {
            result = result or 2
        }

        if (colorTargetState.writeBlue()) {
            result = result or 4
        }

        return result
    }

    @JvmStatic fun toVk(mode: GpuSurface.PresentMode): Int {
        return when (mode) {
            GpuSurface.PresentMode.IMMEDIATE -> 0
            GpuSurface.PresentMode.MAILBOX -> 1
            GpuSurface.PresentMode.FIFO -> 2
            GpuSurface.PresentMode.FIFO_RELAXED -> 3
        }
    }

    /**
     * Not registered: the game only has 32 element ids and mods like Distant Horizons hard-code some of them.
     * Read offsets of formats that use these with [vertexOffset].
     */
    @JvmStatic fun vertexElement(type: VertexFormatElement.Type, count: Int): VertexFormatElement {
        val id = VertexFormatElement.MAX_COUNT - 1
        //? if >= 26.1 {
        return VertexFormatElement(id, 0, type, false, count)
        //?} else {
        /*return VertexFormatElement(id, 0, type, VertexFormatElement.Usage.GENERIC, count)
        *///?}
    }

    @JvmStatic fun vertexOffset(format: VertexFormat, index: Int): Int {
        val elements = format.elements
        val element = elements[index]
        if (VertexFormatElement.byId(element.id()) === element) {
            return format.getOffset(element)
        }
        var offset = 0
        for (i in 0 until index) {
            offset += elements[i].byteSize()
        }
        return offset
    }
}
