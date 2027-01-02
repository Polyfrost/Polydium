package org.polyfrost.polydium.vulkan.glsl

import java.nio.IntBuffer

internal class SpirvReflection private constructor() {
    class Resource(@JvmField val name: String, @JvmField val id: Int, @JvmField val typeId: Int)

    @JvmField val uniformBuffers: MutableList<Resource> = ArrayList()

    @JvmField val sampledImages: MutableList<Resource> = ArrayList()

    @JvmField val stageInputs: MutableList<Resource> = ArrayList()

    @JvmField val stageOutputs: MutableList<Resource> = ArrayList()

    private val names = HashMap<Int, String>()
    private val decorationOffsets = HashMap<Int, MutableMap<Int, Int>>()
    private val builtinMemberStructs = HashSet<Int>()
    private val types = HashMap<Int, IntArray>()

    fun decorationOffset(resource: Resource, decoration: Int): Int = decorationOffsets[resource.id]?.get(decoration)
        ?: throw ShaderCompileException("Couldn't find byte offset for location decoration of ${resource.name}")

    fun imageDimension(typeId: Int): Int {
        var type = types[stripArrays(pointee(typeId))]
        if (type != null && type[0] == OP_TYPE_SAMPLED_IMAGE) type = types[type[2]]
        return if (type != null && type[0] == OP_TYPE_IMAGE) type[3] else 0
    }

    fun baseType(typeId: Int): Int {
        var type = types[stripArrays(pointee(typeId))]
        while (type != null && (type[0] == OP_TYPE_VECTOR || type[0] == OP_TYPE_MATRIX)) type = types[type[2]]
        if (type == null) return BASETYPE_UNKNOWN
        return when (type[0]) {
            OP_TYPE_BOOL -> BASETYPE_BOOLEAN

            OP_TYPE_STRUCT -> BASETYPE_STRUCT

            OP_TYPE_INT -> intBaseType(type[2], type[3] != 0)

            OP_TYPE_FLOAT -> when (type[2]) {
                16 -> 12
                32 -> 13
                64 -> 14
                else -> BASETYPE_UNKNOWN
            }

            else -> BASETYPE_UNKNOWN
        }
    }

    private fun read(spirv: IntBuffer) {
        val length = spirv.remaining()
        if (length < HEADER_WORDS || spirv.get(0) != MAGIC) throw ShaderCompileException("Couldn't parse spirv (bad header)")

        val module = Module()
        var offset = HEADER_WORDS
        while (offset < length) {
            val wordCount = spirv.get(offset) ushr 16
            if (wordCount == 0 || offset + wordCount > length) throw ShaderCompileException("Couldn't parse spirv (truncated instruction)")
            readInstruction(spirv, offset, wordCount, module)
            offset += wordCount
        }

        for (variable in module.variables) addResource(variable[0], variable[1], variable[2], module)
    }

    // What only the first pass needs to remember
    private class Module {
        val variables = ArrayList<IntArray>()
        var interfaceIds: MutableSet<Int>? = null
        val builtinIds = HashSet<Int>()
        val blockIds = HashSet<Int>()
    }

    private fun readInstruction(spirv: IntBuffer, offset: Int, wordCount: Int, module: Module) {
        val end = offset + wordCount
        when (val opcode = spirv.get(offset) and 0xFFFF) {
            OP_NAME -> names[spirv.get(offset + 1)] = readString(spirv, offset + 2, end)

            OP_ENTRY_POINT -> if (module.interfaceIds == null) {
                val ids = HashSet<Int>()
                for (i in offset + 3 + stringWords(spirv, offset + 3, end) until end) ids.add(spirv.get(i))
                module.interfaceIds = ids
            }

            OP_DECORATE -> if (wordCount >= 3) {
                val target = spirv.get(offset + 1)
                val decoration = spirv.get(offset + 2)
                if (decoration == DECORATION_BUILTIN) module.builtinIds.add(target)
                if (decoration == DECORATION_BLOCK) module.blockIds.add(target)
                if (wordCount >= 4) decorationOffsets.getOrPut(target) { HashMap() }[decoration] = offset + 3
            }

            OP_MEMBER_DECORATE -> if (wordCount >= 4 && spirv.get(offset + 3) == DECORATION_BUILTIN) builtinMemberStructs.add(spirv.get(offset + 1))

            OP_TYPE_BOOL, OP_TYPE_INT, OP_TYPE_FLOAT, OP_TYPE_VECTOR, OP_TYPE_MATRIX, OP_TYPE_IMAGE, OP_TYPE_SAMPLED_IMAGE,
            OP_TYPE_ARRAY, OP_TYPE_RUNTIME_ARRAY, OP_TYPE_STRUCT -> types[spirv.get(offset + 1)] = typeInfo(spirv, opcode, offset, wordCount)

            OP_TYPE_POINTER -> types[spirv.get(offset + 1)] = intArrayOf(opcode, spirv.get(offset + 2), spirv.get(offset + 3))

            OP_VARIABLE -> module.variables.add(intArrayOf(spirv.get(offset + 1), spirv.get(offset + 2), spirv.get(offset + 3)))
        }
    }

    private fun addResource(typeId: Int, id: Int, storage: Int, module: Module) {
        val underlying = stripArrays(pointee(typeId))
        val type = types[underlying] ?: return
        if (id in module.builtinIds || underlying in builtinMemberStructs) return

        val block = underlying in module.blockIds
        when (storage) {
            STORAGE_INPUT, STORAGE_OUTPUT -> if (module.interfaceIds?.contains(id) != false) {
                val resource = Resource(if (block) blockName(id, underlying) else name(id), id, typeId)
                (if (storage == STORAGE_INPUT) stageInputs else stageOutputs).add(resource)
            }

            STORAGE_UNIFORM -> if (block) uniformBuffers.add(Resource(blockName(id, underlying), id, typeId))

            STORAGE_UNIFORM_CONSTANT -> if (type[0] == OP_TYPE_SAMPLED_IMAGE) sampledImages.add(Resource(name(id), id, typeId))
        }
    }

    private fun name(id: Int): String = names[id].orEmpty()

    private fun blockName(variableId: Int, blockTypeId: Int): String =
        name(blockTypeId).ifEmpty { name(variableId).ifEmpty { "_${blockTypeId}_$variableId" } }

    private fun pointee(typeId: Int): Int {
        val type = types[typeId]
        return if (type != null && type[0] == OP_TYPE_POINTER) type[2] else typeId
    }

    private fun stripArrays(typeId: Int): Int {
        var id = typeId
        var type = types[id]
        while (type != null && (type[0] == OP_TYPE_ARRAY || type[0] == OP_TYPE_RUNTIME_ARRAY)) {
            id = type[2]
            type = types[id]
        }
        return id
    }

    companion object {
        const val DECORATION_LOCATION = 30
        const val DECORATION_BINDING = 33

        private const val BASETYPE_UNKNOWN = 0
        private const val BASETYPE_BOOLEAN = 2
        private const val BASETYPE_STRUCT = 15

        private const val MAGIC = 0x07230203
        private const val HEADER_WORDS = 5

        private const val OP_NAME = 5
        private const val OP_ENTRY_POINT = 15
        private const val OP_TYPE_BOOL = 20
        private const val OP_TYPE_INT = 21
        private const val OP_TYPE_FLOAT = 22
        private const val OP_TYPE_VECTOR = 23
        private const val OP_TYPE_MATRIX = 24
        private const val OP_TYPE_IMAGE = 25
        private const val OP_TYPE_SAMPLED_IMAGE = 27
        private const val OP_TYPE_ARRAY = 28
        private const val OP_TYPE_RUNTIME_ARRAY = 29
        private const val OP_TYPE_STRUCT = 30
        private const val OP_TYPE_POINTER = 32
        private const val OP_VARIABLE = 59
        private const val OP_DECORATE = 71
        private const val OP_MEMBER_DECORATE = 72

        private const val DECORATION_BLOCK = 2
        private const val DECORATION_BUILTIN = 11

        private const val STORAGE_UNIFORM_CONSTANT = 0
        private const val STORAGE_INPUT = 1
        private const val STORAGE_UNIFORM = 2
        private const val STORAGE_OUTPUT = 3

        fun parse(spirv: IntBuffer): SpirvReflection {
            val reflection = SpirvReflection()
            try {
                reflection.read(spirv)
            } catch (e: RuntimeException) {
                throw ShaderCompileException("Couldn't parse spirv ($e)")
            }
            return reflection
        }

        private fun intBaseType(width: Int, signed: Boolean): Int {
            val signedType = when (width) {
                8 -> 3
                16 -> 5
                32 -> 7
                64 -> 9
                else -> return BASETYPE_UNKNOWN
            }
            return if (signed) signedType else signedType + 1
        }

        private fun typeInfo(spirv: IntBuffer, opcode: Int, offset: Int, wordCount: Int): IntArray {
            val info = IntArray(Math.max(4, wordCount))
            info[0] = opcode
            for (i in 1 until wordCount) info[i] = spirv.get(offset + i)
            return info
        }

        private fun stringWords(spirv: IntBuffer, start: Int, end: Int): Int {
            for (i in start until end) {
                val word = spirv.get(i)
                if ((word and 0xFF) == 0 || (word and 0xFF00) == 0 || (word and 0xFF0000) == 0 || (word ushr 24) == 0) return i - start + 1
            }
            return end - start
        }

        private fun readString(spirv: IntBuffer, start: Int, end: Int): String {
            val bytes = ByteArray((end - start) * 4)
            for (i in bytes.indices) {
                val b = (spirv.get(start + i / 4) ushr (i % 4 * 8)).toByte()
                if (b.toInt() == 0) return String(bytes, 0, i, Charsets.UTF_8)
                bytes[i] = b
            }
            return String(bytes, Charsets.UTF_8)
        }
    }
}
