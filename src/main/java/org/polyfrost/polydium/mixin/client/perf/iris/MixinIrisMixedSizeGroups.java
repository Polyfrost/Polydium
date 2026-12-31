package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import net.irisshaders.iris.shaderpack.properties.PackDirectives;
import net.irisshaders.iris.targets.ColorAttachmentPlan;
import net.irisshaders.iris.targets.RenderTargets;
import net.irisshaders.iris.targets.WorldRenderTargets.Phase;
import org.joml.Vector2i;
import org.polyfrost.polydium.client.perf.IrisMixedSizes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

// Programs whose targets differ in size can't share a framebuffer: the smallest target would cut off all of them
@Pseudo
@Mixin(targets = "net.irisshaders.iris.targets.WorldRenderTargets", remap = false)
public abstract class MixinIrisMixedSizeGroups {
    @Shadow
    @Final
    private RenderTargets targets;
    @Shadow
    @Final
    private Map<Phase, List<ColorAttachmentPlan>> plans;

    @Unique
    private final Map<Phase, Map<Set<Vector2i>, ColorAttachmentPlan.Builder>> polydium$builders = new EnumMap<>(Phase.class);

    @Shadow
    public abstract Set<Integer> getFlippedBuffers(Phase phase);

    @Inject(method = "register", at = @At("TAIL"), require = 0)
    private void polydium$registerBySize(String name, int[] drawBuffers, List<Phase> phases, CallbackInfo ci) {
        PackDirectives directives = ((IrisRenderTargetsAccessor) this.targets).polydium$packDirectives();
        Set<Vector2i> sizes = IrisMixedSizes.sizes(drawBuffers,
                buffer -> directives.getTextureScaleOverride(buffer, IrisMixedSizes.PROBE, IrisMixedSizes.PROBE));

        for (Phase phase : phases) {
            if (phase != Phase.SHADOW) {
                this.polydium$builders.computeIfAbsent(phase, ignored -> polydium$screenFirst())
                        .computeIfAbsent(sizes, ignored -> new ColorAttachmentPlan.Builder())
                        .program(name, drawBuffers, this.getFlippedBuffers(phase));
            }
        }
    }

    // Passes open on the first group, so this order avoids a switch before most draws
    @Unique
    private static Map<Set<Vector2i>, ColorAttachmentPlan.Builder> polydium$screenFirst() {
        Map<Set<Vector2i>, ColorAttachmentPlan.Builder> builders = new LinkedHashMap<>();
        builders.put(IrisMixedSizes.SCREEN, new ColorAttachmentPlan.Builder());
        return builders;
    }

    @Inject(method = "plans", at = @At("HEAD"), require = 0)
    private void polydium$groupBySize(Phase phase, CallbackInfoReturnable<List<ColorAttachmentPlan>> cir) {
        Map<Set<Vector2i>, ColorAttachmentPlan.Builder> builders = this.polydium$builders.remove(phase);
        if (builders != null) {
            List<ColorAttachmentPlan> screen = Objects.requireNonNull(builders.get(IrisMixedSizes.SCREEN)).buildGroups(this.targets.maxDrawBuffers());
            if (builders.size() > 1 && !screen.isEmpty() && screen.getFirst().targets().isEmpty()) {
                builders.remove(IrisMixedSizes.SCREEN);
                ColorAttachmentPlan.Builder first = builders.values().iterator().next();
                screen.getFirst().programNames().forEach(name -> first.program(name, new int[0], Set.of()));
            }

            this.plans.put(phase, builders.values().stream()
                    .flatMap(builder -> builder.buildGroups(this.targets.maxDrawBuffers()).stream()).toList());
        }
    }
}
//?}
