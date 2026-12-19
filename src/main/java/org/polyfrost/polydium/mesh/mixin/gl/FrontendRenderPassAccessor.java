/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/mixin/minecraft/FrontendRenderPassAccessor.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.gl;

//? if >= 26.2 {
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
//? if >= 26.3 {
import com.mojang.renderpearl.frontend.FrontendRenderPass;
//?} else
/*import com.mojang.blaze3d.systems.RenderPass;*/
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

//? if >= 26.3 {
@Mixin(FrontendRenderPass.class)
//?} else
/*@Mixin(RenderPass.class)*/
public interface FrontendRenderPassAccessor {
    //? if >= 26.3 {
    @Accessor("uniforms")
    HashMap<String, Object> nvidium$getUniforms();
    //?}

    @Accessor("backend")
    RenderPassBackend polydium$meshBackend();

    @Accessor("colorAttachments")
    List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> polydium$meshColorAttachments();
}
//?}
