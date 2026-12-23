package org.polyfrost.polydium.client.perf;

//? if >= 26.3 {
import com.mojang.renderpearl.api.commands.RenderPass.RenderArea;
//? if >= 26.4 {
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
//?}
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

//? if >= 26.4
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;
//? if >= 26.4
import java.util.function.Supplier;

public final class IrisMixedSizes {
    // Bigger than any texture, so a target with a fixed size never looks like one that scales with the window
    public static final int PROBE = 1 << 30;

    public static final Set<Vector2i> SCREEN = Set.of(new Vector2i(PROBE, PROBE));

    private IrisMixedSizes() {
    }

    public static Set<Vector2i> sizes(int[] drawBuffers, IntFunction<Vector2i> size) {
        if (drawBuffers.length == 0)
            return SCREEN;

        Set<Vector2i> sizes = new HashSet<>();
        for (int buffer : drawBuffers)
            sizes.add(size.apply(buffer));
        return sizes;
    }

    public static RenderArea clip(RenderArea area, List<Vector2i> attachments) {
        int width = area.width();
        int height = area.height();
        for (Vector2i attachment : attachments) {
            width = Math.min(width, attachment.x - area.x());
            height = Math.min(height, attachment.y - area.y());
        }
        return width == area.width() && height == area.height() ? area : new RenderArea(area.x(), area.y(), width, height);
    }

    public static Vector2i size(GpuTextureView view) {
        return new Vector2i(view.getWidth(0), view.getHeight(0));
    }

    public static RenderArea clip(RenderArea area, List<GpuTextureView> colors, @Nullable GpuTextureView depth) {
        RenderArea clipped = clip(area, colors.stream().map(IrisMixedSizes::size).toList());
        return depth == null ? clipped : clip(clipped, List.of(size(depth)));
    }

    //? if >= 26.4 {
    // The vanilla builder rejects attachments of different sizes. This one clips the pass to the area they share
    public static final class DescriptorBuilder extends RenderPassDescriptor.Builder {
        private final Supplier<String> label;
        private final RenderPassLayout layout;
        private final List<RenderPassDescriptor.Attachment> attachments = new ArrayList<>();

        public DescriptorBuilder(Supplier<String> label, RenderPassLayout layout) {
            super(label, layout);
            this.label = label;
            this.layout = layout;
        }

        @Override
        public void withAttachment(RenderPassDescriptor.Attachment attachment) {
            this.attachments.add(attachment);
        }

        @Override
        public RenderPassDescriptor build(RenderArea area) {
            List<GpuTextureView> views = this.attachments.stream().map(RenderPassDescriptor.Attachment::textureView).toList();
            return new RenderPassDescriptor(this.label, this.layout, this.attachments, clip(area, views, null));
        }
    }
    //?}
}
//?}
