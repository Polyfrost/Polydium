package org.polyfrost.polydium.compat

object OptiGuiIniTexture {
    private const val KEY = "interaction.texture"

    @JvmStatic fun withDefault(selectors: Iterable<Pair<String, String>>, replaceableTextures: Set<*>): Iterable<Pair<String, String>> {
        if (replaceableTextures.size != 1)
            return selectors

        val result = ArrayList<Pair<String, String>>()
        result.add(Pair(KEY, replaceableTextures.first().toString()))
        for (selector in selectors) {
            if (KEY == selector.first)
                return selectors
            result.add(selector)
        }
        return result
    }
}
