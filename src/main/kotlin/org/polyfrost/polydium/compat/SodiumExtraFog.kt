package org.polyfrost.polydium.compat

//? if >= 26.3 {
object SodiumExtraFog {
    @JvmStatic
    fun moveVaryings(source: String): String = source
        .replace("layout(location = 4) out float v_PlanarDistance;", "layout(location = 13) out float v_PlanarDistance;")
        .replace("layout(location = 4) in float v_PlanarDistance;", "layout(location = 13) in float v_PlanarDistance;")
        .replace("layout(location = 5) out vec2 v_SodiumExtraCylindricalDistance;", "layout(location = 14) out vec2 v_SodiumExtraCylindricalDistance;")
        .replace("layout(location = 5) in vec2 v_SodiumExtraCylindricalDistance;", "layout(location = 14) in vec2 v_SodiumExtraCylindricalDistance;")
}
//?}
