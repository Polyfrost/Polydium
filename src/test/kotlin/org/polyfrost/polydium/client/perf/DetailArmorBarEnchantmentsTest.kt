package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class DetailArmorBarEnchantmentsTest {
    private fun find(vararg components: Any) = DetailArmorBarEnchantments.find(DetailArmorBarEnchantments.readKey(*components))

    private fun store(
        totals: Map<*, *>,
        vararg components: Any,
    ) = DetailArmorBarEnchantments.store(DetailArmorBarEnchantments.readKey(*components), totals)

    @Test
    fun `hits only on the same components in the same order`() {
        val helmet = Any()
        val boots = Any()
        val single = HashMap<Any, Any>()
        val both = HashMap<Any, Any>()
        store(single, helmet)
        store(both, helmet, boots)

        assertSame(single, find(helmet))
        assertSame(both, find(helmet, boots))
        assertNull(find(boots))
        assertNull(find(boots, helmet))
        assertNull(find(helmet, Any()))
    }

    @Test
    fun `equal but replaced components miss`() {
        store(HashMap<Any, Any>(), listOf("protection"))
        assertNull(find(ArrayList(listOf("protection"))))
    }

    @Test
    fun `oldest entry is dropped first`() {
        val components = List(DetailArmorBarEnchantments.SLOTS + 1) { Any() }
        val totals = components.map { HashMap<Any, Any>() }
        components.forEachIndexed { i, component -> store(totals[i], component) }

        assertNull(find(components.first()))
        for (i in 1..DetailArmorBarEnchantments.SLOTS) assertSame(totals[i], find(components[i]))
    }
}
