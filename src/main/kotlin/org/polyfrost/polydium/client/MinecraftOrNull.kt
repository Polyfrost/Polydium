package org.polyfrost.polydium.client

import net.minecraft.client.Minecraft

/**
 * Returns the running game, or null before its constructor has run. The game declares its own getter as never null.
 */
internal fun minecraftOrNull(): Minecraft? = Minecraft.getInstance()
