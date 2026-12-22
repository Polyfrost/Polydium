package org.polyfrost.polydium.client.perf

//? if >= 1.21.5 {
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack

interface CullingHead {
    fun `polydium$getCullingHead`(): ItemStack?

    fun `polydium$setCullingHead`(head: ItemStack)

    fun interface Tracker {
        fun `polydium$trackFor`(owner: CullingHead)
    }

    companion object {
        @JvmField val PLAIN_HEAD_SLOT: ClassValue<Boolean> = object : ClassValue<Boolean>() {
            override fun computeValue(type: Class<*>): Boolean = keepsHeadSlot(type)
        }

        private fun keepsHeadSlot(type: Class<*>): Boolean {
            try {
                var c: Class<*>? = type
                while (c != null && c !== LivingEntity::class.java) {
                    for (method in c.declaredMethods)
                        if (!Modifier.isStatic(method.modifiers) && method.returnType === ItemStack::class.java && method.parameterCount == 1 && method.parameterTypes[0] === EquipmentSlot::class.java)
                            return false
                    c = c.superclass
                }
                return true
            } catch (ignored: LinkageError) {
                return false
            }
        }
    }
}
//?}
