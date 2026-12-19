package org.polyfrost.polydium.client.perf;

//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

public final class MainPassSwap {

    private static RenderPass reopened;
    private static ReopenedMainPass open;
    private static RenderPass replaced;
    private static RenderPass taken;

    private MainPassSwap() {
    }

    public static RenderPass reopen(RenderPass closed, RenderTarget target, @Nullable Consumer<RenderPass> setup) {
        ReopenedMainPass pass = new ReopenedMainPass(target, setup);

        reopened(closed, pass);
        open = pass;

        return pass;
    }

    static void reopened(RenderPass closed, RenderPass pass) {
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

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static RenderPass reclaim(RenderPass pass) {
        RenderPass current = pass == replaced && taken != null ? taken : pass;

        replaced = null;
        taken = null;

        return current;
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
