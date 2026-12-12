package org.polyfrost.polydium.client.perf;

//? if >= 26.3 {
import com.mojang.renderpearl.api.commands.RenderPass;

public final class MainPassSwap {

    private static RenderPass reopened;
    private static RenderPass replaced;
    private static RenderPass taken;

    private MainPassSwap() {
    }

    public static void reopened(RenderPass closed, RenderPass pass) {
        if (reopened != null)
            reopened.close();
        else
            replaced = closed;

        reopened = pass;
    }

    public static RenderPass peek() {
        return reopened;
    }

    public static RenderPass take() {
        RenderPass pass = reopened;

        reopened = null;

        if (pass != null)
            taken = pass;

        return pass;
    }

    public static RenderPass reclaim(RenderPass pass) {
        RenderPass current = pass == replaced && taken != null ? taken : pass;

        replaced = null;
        taken = null;

        return current;
    }
}
//?}
