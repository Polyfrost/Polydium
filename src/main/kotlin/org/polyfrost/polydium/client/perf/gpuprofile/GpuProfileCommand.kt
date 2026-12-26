package org.polyfrost.polydium.client.perf.gpuprofile

import com.mojang.brigadier.arguments.IntegerArgumentType
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

//? if >= 26.1 {
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal
//?} else {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal
*///?}

object GpuProfileCommand {
    private const val DEFAULT_SECONDS = 10
    private const val MAX_SECONDS = 120

    @JvmStatic fun register() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ -> dispatcher.register(literal("polydium").then(literal("gpuprofile")
            .executes { command -> run(command.source, DEFAULT_SECONDS) }
            .then(argument("seconds", IntegerArgumentType.integer(1, MAX_SECONDS))
                .executes { command -> run(command.source, IntegerArgumentType.getInteger(command, "seconds")) }))) }
    }

    @JvmStatic private fun run(source: FabricClientCommandSource, seconds: Int): Int {
        val started = GpuProfiler.start(seconds) { summary ->
            source.sendFeedback(Component.literal(summary))
            Minecraft.getInstance().keyboardHandler.clipboard = summary
        }

        if (!started) {
            source.sendError(Component.literal("A GPU profile is already being recorded"))

            return 0
        }

        source.sendFeedback(Component.literal("Recording GPU timings for $seconds s. Keep playing normally."))

        return 1
    }
}
