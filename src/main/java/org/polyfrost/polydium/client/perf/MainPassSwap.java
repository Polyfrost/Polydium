package org.polyfrost.polydium.client.perf;

//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;

public final class MainPassSwap {

    private static ReopenedMainPass reopened;
    private static ReopenedMainPass open;

    private MainPassSwap() {
    }

    public static RenderPass reopen(RenderTarget target) {
        if (reopened != null)
            reopened.close();

        reopened = new ReopenedMainPass(target);
        open = reopened;

        return reopened;
    }

    public static RenderPass peek() {
        return reopened;
    }

    public static RenderPass take() {
        RenderPass pass = reopened;

        reopened = null;

        return pass;
    }

    public static boolean owns(RenderPass pass) {
        return pass instanceof ReopenedMainPass;
    }

    public static void suspend() {
        if (open != null)
            open.suspend();
    }

    static void closed(ReopenedMainPass pass) {
        if (open == pass)
            open = null;
    }
}
//?}
