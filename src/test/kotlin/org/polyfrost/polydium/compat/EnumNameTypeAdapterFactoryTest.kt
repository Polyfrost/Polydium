package org.polyfrost.polydium.compat

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class EnumNameTypeAdapterFactoryTest {
    private val gson = GsonBuilder().registerTypeAdapterFactory(EnumNameTypeAdapterFactory).create()

    @Test
    fun `never calls toString and round-trips fields and map values`() {
        val config = Config().apply {
            mode = Loud.B
            overrides["zombie"] = Loud.A
        }
        val json = gson.toJson(config)
        assertEquals("""{"mode":"B","overrides":{"zombie":"A"}}""", json)

        val read = gson.fromJson(json, Config::class.java)
        assertSame(Loud.B, read.mode)
        assertSame(Loud.A, read.overrides["zombie"])
    }

    @Test
    fun `matches gson for a plain enum`() {
        for (value in Plain.entries) assertEquals(Gson().toJson(value), gson.toJson(value))
        assertEquals(Plain.TWO, gson.fromJson("\"TWO\"", Plain::class.java))
        assertNull(gson.fromJson("\"THREE\"", Plain::class.java))
    }

    private class Config {
        var mode: Loud? = null
        val overrides = LinkedHashMap<String, Loud>()
    }

    private enum class Loud {
        A,
        B;

        override fun toString(): String = error("toString called")
    }

    private enum class Plain { ONE, TWO }
}
