//~ identifier
package org.polyfrost.polydium.client.perf;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
//? if >= 1.21.4 {
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.renderer.LevelTargetBundle;
//?} else {
/*import net.minecraft.server.packs.resources.ResourceProvider;
import org.slf4j.LoggerFactory;
*///?}

public final class MenuBlur {
    //? if >= 1.21.4 {
    private static final Identifier CHAIN = Identifier.fromNamespaceAndPath("polydium", "menu_blur");
    //?} else {
    /*private static final Identifier CHAIN = Identifier.fromNamespaceAndPath("polydium", "shaders/post/menu_blur.json");
    private static PostChain chain;
    private static int width, height;
    *///?}

    private MenuBlur() {
    }

    private static int scale(int radius) {
        return radius >= 8 ? 4 : radius >= 4 ? 2 : 1;
    }

    //? if >= 1.21.4 {
    public static boolean process(RenderTarget main, GraphicsResourceAllocator allocator) {
        Minecraft minecraft = Minecraft.getInstance();
        int radius = minecraft.options.getMenuBackgroundBlurriness();
        if (radius < 1) return true;
        PostChain chain = minecraft.getShaderManager().getPostChain(CHAIN, LevelTargetBundle.MAIN_TARGETS);
        if (chain == null) return false;

        int scale = scale(radius);
        //? if < 1.21.5 {
        /*chain.setUniform("Radius", radius);
        chain.setUniform("Scale", scale);
        *///?}
        FrameGraphBuilder frame = new FrameGraphBuilder();
        PostChain.TargetBundle targets = PostChain.TargetBundle.of(PostChain.MAIN_TARGET_ID, frame.importExternal("main", main));
        //? if >= 1.21.8 || < 1.21.5 {
        chain.addToFrame(frame, Math.ceilDiv(main.width, scale), Math.ceilDiv(main.height, scale), targets);
        //?} else {
        /*chain.addToFrame(frame, Math.ceilDiv(main.width, scale), Math.ceilDiv(main.height, scale), targets, pass -> {
            pass.setUniform("Radius", (float) radius);
            pass.setUniform("Scale", (float) scale);
        });
        *///?}
        frame.execute(allocator);
        return true;
    }
    //?} else {
    /*public static void load(ResourceProvider resources) {
        close();
        Minecraft minecraft = Minecraft.getInstance();
        try {
            chain = new PostChain(minecraft.getTextureManager(), resources, minecraft.getMainRenderTarget(), CHAIN);
            width = height = -1;
        } catch (Exception e) {
            LoggerFactory.getLogger("polydium/perf").warn("Failed to load menu blur, using vanilla blur", e);
        }
    }

    public static void close() {
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }

    public static boolean process(float partialTick) {
        if (chain == null) return false;
        int radius = Minecraft.getInstance().options.getMenuBackgroundBlurriness();
        if (radius < 1) return true;

        int scale = scale(radius);
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        int w = Math.ceilDiv(main.width, scale), h = Math.ceilDiv(main.height, scale);
        if (w != width || h != height) {
            chain.resize(w, h);
            width = w;
            height = h;
        }
        chain.setUniform("Radius", radius);
        chain.setUniform("Scale", scale);
        chain.process(partialTick);
        return true;
    }
    *///?}
}
