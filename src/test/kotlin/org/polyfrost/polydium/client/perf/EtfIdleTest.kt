package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.entity.animal.chicken.Chicken
import net.minecraft.world.entity.animal.cow.Cow
import net.minecraft.world.entity.animal.cow.MushroomCow
import net.minecraft.world.entity.animal.pig.Pig
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Creeper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EtfIdleTest {
    private enum class Mode { None, Other }

    // The last ones are the vanilla textures (1.21.11 to 26.4.1) whose names look like ETF's
    private val vanilla = setOf(
        "minecraft:textures/entity/cow/cow.png",
        "minecraft:textures/entity/wolf/wolf1.png",
        "minecraft:textures/entity/villager/profession/farmer.png",
        "minecraft:textures/entity/villager/profession/farmer.png.mcmeta",
        "minecraft:textures/entity/equipment/humanoid/iron.png",
        "minecraft:textures/block/debug.png",
        "minecraft:textures/block/debug2.png",
        "minecraft:textures/painting/aztec.png",
        "minecraft:textures/painting/aztec2.png",
        "minecraft:textures/particle/explosion_1.png",
        "minecraft:textures/particle/explosion_12.png",
        "minecraft:textures/particle/sga_e.png",
        // downloaded with the sounds and languages, so not in the game's jar
        "realms:textures/gui/images/1.png",
        "realms:textures/gui/images/12.png",
    )

    private fun assertFound(id: String) = assertEquals("found $id", EtfIdle.resourceReason(vanilla + id))

    private fun assertIdle(vararg ids: String) = assertNull(EtfIdle.resourceReason(vanilla + ids))

    @Test
    fun `stays idle without a pack for ETF or EMF`() {
        assertIdle()
        assertNull(EtfIdle.resourceReason(emptySet()))
    }

    @Test
    fun `finds random textures`() {
        assertFound("minecraft:textures/entity/cow/cow2.png")
        assertFound("minecraft:textures/entity/wolf/wolf1.2.png")
        assertFound("minecraft:textures/entity/equipment/humanoid/iron2.png")
        assertFound("minecraft:textures/entity/cow/cow.properties")
        assertFound("minecraft:optifine/random/entity/cow/cow2.png")
        assertFound("minecraft:optifine/mob/cow2.png")
        assertFound("minecraft:etf/random/entity/cow/cow.properties")
    }

    @Test
    fun `finds glowing, blinking and enchanted textures`() {
        for (suffix in listOf("_e", "_blink", "_blink2", "_enchant")) assertFound("minecraft:textures/entity/cow/cow$suffix.png")
        assertFound("minecraft:textures/trims/entity/humanoid/coast_e.png")
        assertFound("minecraft:textures/item/iron_sword_e.png")
        // these name a suffix of the pack's own
        assertFound("minecraft:optifine/emissive.properties")
        assertFound("minecraft:etf/emissive.properties")
        assertFound("minecraft:textures/emissive.properties")
    }

    @Test
    fun `finds custom models`() {
        assertFound("minecraft:optifine/cem/cow.jem")
        assertFound("minecraft:emf/cem/cow/cow.jem")
        assertFound("minecraft:optifine/cem/cow_legs.jpm")
    }

    @Test
    fun `looks in every namespace`() {
        assertFound("somemod:textures/entity/thing/thing_e.png")
        assertFound("somemod:optifine/cem/thing.jem")
    }

    @Test
    fun `ignores what cannot change a mob`() {
        assertIdle("continuity:optifine/ctm/default/glass/glass.properties", "minecraft:optifine/sky/world0/sky1.png", "minecraft:optifine/colormap/water.png")
        // without the texture it would be a variant of
        assertIdle("minecraft:textures/entity/cow/calf2.png")
        // anything not known to be harmless counts
        assertFound("minecraft:optifine/cit/sword.properties")
        assertFound("minecraft:optifine/new_feature/file.txt")
    }

    @Test
    fun `only settings at their inactive value are harmless`() {
        assertTrue(EtfIdle.harmless(false, false))
        assertFalse(EtfIdle.harmless(true, false))
        assertTrue(EtfIdle.harmless(Mode.None, "None"))
        assertFalse(EtfIdle.harmless(Mode.Other, "None"))
        assertTrue(EtfIdle.harmless(HashMap<String, Boolean>(), mapOf<String, Boolean>()))
        assertFalse(EtfIdle.harmless(hashMapOf("entity.minecraft.cow" to true), mapOf<String, Boolean>()))
        assertFalse(EtfIdle.harmless(null, false))
    }

    @Test
    fun `only vanilla mobs whose renderer does not read the state are eligible`() {
        for (type in listOf(Cow::class.java, Creeper::class.java)) assertTrue(EtfIdle.eligible(type), type.name)
        for (type in listOf(LocalPlayer::class.java, MushroomCow::class.java, Chicken::class.java, Pig::class.java, ItemEntity::class.java, String::class.java)) {
            assertFalse(EtfIdle.eligible(type), type.name)
        }
    }
}
//?}
