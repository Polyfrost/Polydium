package org.polyfrost.polydium.client

//? if >= 1.21.11 && < 26.3 {
/*import java.io.IOException
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.Resource
import net.minecraft.server.packs.resources.ResourceManager
import org.slf4j.LoggerFactory
*///?}

object LooseUniformShaders {
    private val COMMENT = Regex("""/\*[\s\S]*?\*/|//[^\n]*""")
    private val PROJECTION = Uniform("ProjMat")
    private val COLOR = Uniform("ColorModulator")

    private class Uniform(@JvmField val name: String) {
        @JvmField val declaration = Regex("""\buniform\s+(?:(?:lowp|mediump|highp)\s+)?\w+\s+(?:\w+\s*,\s*)*$name\s*[,;](?![^{}]*\})""")

        @JvmField val factor = Regex("""\*=?\s*$name\b(?!\s*[.\[])|\b$name\s*\*""")
    }

    class Layer<R>(@JvmField val pack: String, @JvmField val broken: Boolean, @JvmField val resource: R)

    fun isBroken(path: String, source: String): Boolean {
        val uniform = when {
            path.endsWith(".vsh") -> PROJECTION
            path.endsWith(".fsh") -> COLOR
            else -> return false
        }
        if (!source.contains(uniform.name)) return false
        val code = unconditionalCode(source)
        return uniform.declaration.containsMatchIn(code) && uniform.factor.containsMatchIn(code)
    }

    private fun unconditionalCode(source: String): String {
        val out = StringBuilder()
        var depth = 0
        for (line in GlslLines.joinContinuations(COMMENT.replace(source, " ")).split("\n")) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#")) {
                val directive = trimmed.substring(1).trimStart()
                if (directive.startsWith("if")) depth++
                else if (directive.startsWith("endif")) depth--
            } else if (depth == 0) {
                out.append(line).append('\n')
            }
        }
        return out.toString()
    }

    fun <K, R> pick(stacks: Map<K, List<Layer<R>>>): Map<K, R>? {
        val skipped = HashSet<String>()
        while (true) {
            val picked = LinkedHashMap<K, R>()
            var broken = false
            for ((key, layers) in stacks) {
                val top = layers.lastOrNull { it.pack !in skipped } ?: return null
                if (top.broken) {
                    skipped.add(top.pack)
                    broken = true
                }
                picked[key] = top.resource
            }
            if (!broken) return picked
        }
    }

    //? if >= 1.21.11 && < 26.3 {
    /*private val LOGGER = LoggerFactory.getLogger("Polydium")

    @JvmStatic fun replaceBroken(files: Map<Identifier, Resource>, manager: ResourceManager): Map<Identifier, Resource> {
        val result = HashMap(files)
        for ((location, top) in files) {
            val path = location.path
            if (location.namespace != "minecraft" || !path.startsWith("shaders/core/") || !isBroken(location, top)) continue

            val name = path.substring(0, path.length - ".vsh".length)
            val stacks = LinkedHashMap<Identifier, List<Layer<Resource>>>()
            for (extension in listOf(".vsh", ".fsh")) {
                val file = location.withPath(name + extension)
                if (file !in files) continue
                stacks[file] = manager.getResourceStack(file).map { Layer(it.sourcePackId(), isBroken(file, it), it) }
            }

            val picked = pick(stacks) ?: continue
            LOGGER.warn("Shader {} from resource pack {} is made for an older Minecraft version and does not work on this one, using the one from {} instead", location, top.sourcePackId(), picked[location]?.sourcePackId())
            result.putAll(picked)
        }
        return result
    }

    private fun isBroken(location: Identifier, resource: Resource): Boolean {
        if (resource.sourcePackId() == "vanilla") return false
        try {
            return isBroken(location.path, resource.openAsReader().use { it.readText() })
        } catch (ignored: IOException) {
            return false
        }
    }
    *///?}
}
