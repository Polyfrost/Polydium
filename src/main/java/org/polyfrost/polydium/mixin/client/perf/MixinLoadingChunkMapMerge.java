package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import org.polyfrost.polydium.client.perf.DebugChartMerge;
import org.spongepowered.asm.mixin.Mixin;

// The GUI compares every element with all earlier ones to layer them, which adds up with one square per chunk
@Mixin(LevelLoadingScreen.class)
public class MixinLoadingChunkMapMerge {
    //? if >= 26.4 {
    @WrapMethod(method = "extractChunksForRendering")
    private static void polydium$mergeChunkSquares(GuiGraphicsExtractor graphics, int xCenter, int yCenter, int size, int margin, ChunkLoadStatusView statusView, boolean showCenter, Operation<Void> original) {
        DebugChartMerge.begin();
        try {
            original.call(graphics, xCenter, yCenter, size, margin, statusView, showCenter);
        } finally {
            DebugChartMerge.end();
        }
    }
    //?} else {
    /*@WrapMethod(method = /^? if >= 26.1 {^/"extractChunksForRendering"/^?} else {^//^"renderChunks"^//^?}^/)
    private static void polydium$mergeChunkSquares(/^? if >= 26.1 {^/GuiGraphicsExtractor/^?} else {^//^GuiGraphics^//^?}^/ graphics, int xCenter, int yCenter, int size, int margin, ChunkLoadStatusView statusView, Operation<Void> original) {
        DebugChartMerge.begin();
        try {
            original.call(graphics, xCenter, yCenter, size, margin, statusView);
        } finally {
            DebugChartMerge.end();
        }
    }
    *///?}
}
//?}
