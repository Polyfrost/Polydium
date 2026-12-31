package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import net.minecraft.client.resources.language.ClientLanguage
import net.minecraft.client.resources.language.LanguageInfo
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.server.packs.resources.ResourceManager
//? if < 1.21.4
/*import net.minecraft.util.profiling.ProfilerFiller*/

import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

@JvmRecord data class PreparedLanguage(val languages: Map<String, LanguageInfo>, val languageStack: List<String>, val defaultRightToLeft: Boolean, val language: ClientLanguage?, val failure: RuntimeException?) {
    fun interface Access {
        fun `polydium$reload`(preparationBarrier: PreparableReloadListener.PreparationBarrier, manager: ResourceManager, taskExecutor: Executor, reloadExecutor: Executor/*? if < 1.21.4 {*//*, reloadProfiler: ProfilerFiller*//*?}*/): CompletableFuture<Void>
    }
}
//?}
