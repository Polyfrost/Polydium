package org.polyfrost.polydium.test

//? if >= 26.3 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.compat.SodiumExtraFog

class SodiumExtraFogTest {
    private fun stage(direction: String, planar: Int, cylindrical: Int) = """
        layout(location = 4) flat $direction vec4 espFogData;
        layout(location = 1) $direction vec2 v_TexCoord;
        layout(location = $planar) $direction float v_PlanarDistance;
        layout(location = $cylindrical) $direction vec2 v_SodiumExtraCylindricalDistance;
    """.trimIndent()

    @Test
    fun `moves only the Sodium Extra varyings, to the same place in both stages`() {
        for (direction in listOf("in", "out"))
            assertEquals(stage(direction, 13, 14), SodiumExtraFog.moveVaryings(stage(direction, 4, 5)))
    }
}
//?}
