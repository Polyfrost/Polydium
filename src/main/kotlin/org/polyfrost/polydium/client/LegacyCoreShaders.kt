package org.polyfrost.polydium.client

import java.util.regex.Pattern

//? if >= 26.3 {
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.Resource
import net.minecraft.server.packs.resources.ResourceManager
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import java.io.IOException
//?}

object LegacyCoreShaders {
    private val LAYOUT_LOCATION = Pattern.compile("layout\\s*\\(\\s*location")

    @JvmStatic fun isLegacy(path: String, source: String): Boolean {
        if (source.contains("#moj_import")) return true
        if (path.endsWith(".glsl")) return source.contains("#version")
        if (path.endsWith(".vsh") || path.endsWith(".fsh")) return !LAYOUT_LOCATION.matcher(source).find()
        return false
    }

    //? if >= 26.3 {
    private val LOGGER = LoggerFactory.getLogger("Polydium")

    @JvmStatic fun replaceLegacy(files: Map<Identifier, Resource>, manager: ResourceManager): Map<Identifier, Resource> {
        var result: MutableMap<Identifier, Resource>? = null
        for (entry in files.entries) {
            val location = entry.key
            val top = entry.value
            if ("vanilla" == top.sourcePackId() || !isLegacy(location, top)) continue
            val fallback = fallback(location, manager.getResourceStack(location))
            if (fallback == null) continue
            LOGGER.warn("Resource pack {} has a pre-26.3 shader {}, using the one from {} instead", top.sourcePackId(), location, fallback.sourcePackId())
            if (result == null) result = HashMap(files)
            result.put(location, fallback)
        }
        return if (result == null) files else result
    }

    @JvmStatic private fun fallback(location: Identifier, stack: List<Resource>): Resource? {
        for (i in stack.size - 2 downTo 0) {
            val resource = stack[i]
            if (!isLegacy(location, resource)) return resource
        }
        return null
    }

    @JvmStatic private fun isLegacy(location: Identifier, resource: Resource): Boolean {
        try {
            return isLegacy(location.path, resource.readAllAsString())
        } catch (ignored: IOException) {
            return false
        }
    }
    //?}
}
