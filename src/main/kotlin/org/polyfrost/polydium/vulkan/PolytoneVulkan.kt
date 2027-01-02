package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.compat.Mods
//? if < 26.1 {
/*import net.mehvahdjukaar.polytone.Polytone
*///?}

/** Binds Polytone's shader inputs on Vulkan, because its own hook only covers OpenGL passes. */
object PolytoneVulkan {
    //? if >= 26.1 {
    private const val MINIMUM = "26.1.2-6.8.3"
    //?} else {
    /*private const val MINIMUM = "1.21.11-6.0.0"
    *///?}

    @JvmField val LOADED: Boolean = Mods.loaded("polytone") && !Mods.loadedBefore("polytone", MINIMUM)

    fun bind(pass: VulkanRenderPass, pipeline: VulkanRenderPipeline) {
        val names = pipeline.inputNames
        if (names.isEmpty()) return
        //? if >= 26.1 {
        val inputs = pipeline.polytoneInputs as PolytoneInputs? ?: PolytoneInputs(pipeline.info, names).also { pipeline.polytoneInputs = it }
        inputs.bind(pass)
        //?} else {
        /*Polytone.POST_CHAINS.setupExtraUniforms(pass, names)
        Polytone.POST_CHAINS.bindExtraSamplers(pass, pipeline.info, names)
        Polytone.SHADER_EFFECTS.tryApply(pass, pipeline.info, names)
        *///?}
    }
}
