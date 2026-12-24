package org.polyfrost.polydium.client.perf;

//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.lwjgl.PointerBuffer;
//? if >= 26.4 {
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import net.minecraft.client.renderer.RenderPassLayouts;
//?}

final class ReopenedMainPass implements RenderPass, TextureList.Binder {

    private final RenderTarget target;
    private final @Nullable Consumer<RenderPass> setup;
    private final List<Supplier<String>> groups = new ArrayList<>();
    private @Nullable RenderPass real;
    private int @Nullable [] scissor;
    //? if >= 26.4 {
    private int @Nullable [] viewport;
    private int subpass;
    //?}
    private boolean closed;

    ReopenedMainPass(RenderTarget target, @Nullable Consumer<RenderPass> setup) {
        this.target = target;
        this.setup = setup;
    }

    void suspend() {
        RenderPass open = this.real;

        if (open == null)
            return;

        this.real = null;

        for (int i = 0; i < this.groups.size(); i++)
            open.popDebugGroup();

        open.close();
    }

    private RenderPass real() {
        RenderPass open = this.real;

        if (open != null)
            return open;

        if (this.closed)
            throw new IllegalStateException("Can't use a closed render pass");

        //? if >= 26.4 {
        open = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Main", RenderPassLayouts.COLOR_DEPTH, this.target.getColorTextureView(), Optional.empty(), this.target.getDepthTextureView(), OptionalDouble.empty());

        for (int i = 0; i < this.subpass; i++)
            open.nextSubpass();
        //?} else
        //open = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Main", this.target.getColorTextureView(), Optional.empty(), this.target.getDepthTextureView(), OptionalDouble.empty());

        RenderSystem.bindDefaultUniforms(open);

        if (this.setup != null)
            this.setup.accept(open);

        for (Supplier<String> group : this.groups)
            open.pushDebugGroup(group);

        //? if >= 26.4 {
        if (this.viewport != null)
            open.setViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
        //?}

        if (this.scissor != null)
            open.enableScissor(this.scissor[0], this.scissor[1], this.scissor[2], this.scissor[3]);

        this.real = open;

        return open;
    }

    @Override
    public boolean polydium$bindTexture(String name, TextureViewAndSampler binding) {
        return this.real() instanceof TextureList.Binder binder && binder.polydium$bindTexture(name, binding);
    }

    //? if >= 26.4 {
    @Override
    public RenderPassLayout layout() {
        return RenderPassLayouts.COLOR_DEPTH;
    }

    @Override
    public RenderPassLayout.Subpass activeSubpass() {
        return RenderPassLayouts.COLOR_DEPTH.subpass(this.subpass);
    }

    @Override
    public void nextSubpass() {
        this.real().nextSubpass();
        this.subpass++;
    }

    @Override
    public void setUniform(String name, GpuTextureView textureView) {
        this.real().setUniform(name, textureView);
    }

    @Override
    public void setViewport(int x, int y, int width, int height) {
        this.viewport = new int[]{x, y, width, height};
        this.real().setViewport(x, y, width, height);
    }
    //?}

    @Override
    public void pushDebugGroup(Supplier<String> label) {
        this.groups.add(label);

        if (this.real != null)
            this.real.pushDebugGroup(label);
    }

    @Override
    public void popDebugGroup() {
        if (!this.groups.isEmpty())
            this.groups.removeLast();

        if (this.real != null)
            this.real.popDebugGroup();
    }

    @Override
    public void writeTimestamp(GpuQueryPool pool, int index) {
        this.real().writeTimestamp(pool, index);
    }

    @Override
    public void setPipeline(CompiledRenderPipeline pipeline) {
        this.real().setPipeline(pipeline);
    }

    @Override
    public void setUniform(String name, @Nullable GpuTextureView textureView, @Nullable GpuSampler sampler) {
        this.real().setUniform(name, textureView, sampler);
    }

    @Override
    public void setUniform(String name, GpuBuffer value) {
        this.real().setUniform(name, value);
    }

    @Override
    public void setUniform(String name, GpuBufferSlice value) {
        this.real().setUniform(name, value);
    }

    @Override
    public void pushConstants(ByteBuffer value) {
        this.real().pushConstants(value);
    }

    @Override
    public void enableScissor(int x, int y, int width, int height) {
        this.scissor = new int[]{x, y, width, height};
        this.real().enableScissor(x, y, width, height);
    }

    @Override
    public void disableScissor() {
        this.scissor = null;

        if (this.real != null)
            this.real.disableScissor();
    }

    @Override
    public void setVertexBuffer(int slot, @Nullable GpuBufferSlice vertexBuffer) {
        this.real().setVertexBuffer(slot, vertexBuffer);
    }

    @Override
    public void setIndexBuffer(GpuBuffer indexBuffer, IndexType indexType) {
        this.real().setIndexBuffer(indexBuffer, indexType);
    }

    @Override
    public void drawIndexed(int indexCount, int instanceCount, int firstIndex, int vertexOffset, int firstInstance) {
        this.real().drawIndexed(indexCount, instanceCount, firstIndex, vertexOffset, firstInstance);
    }

    @Override
    public void multiDrawIndexed(IntBuffer drawParameters, int instanceCount, int firstInstance, int drawCount) {
        this.real().multiDrawIndexed(drawParameters, instanceCount, firstInstance, drawCount);
    }

    @Override
    public void multiDrawIndexed(PointerBuffer firstIndexOffsets, IntBuffer indexCounts, IntBuffer vertexOffsets, int drawCount) {
        this.real().multiDrawIndexed(firstIndexOffsets, indexCounts, vertexOffsets, drawCount);
    }

    @Override
    public void drawIndexedIndirect(GpuBufferSlice commands, int drawCount) {
        this.real().drawIndexedIndirect(commands, drawCount);
    }

    //? if >= 26.4 {
    @Override
    public <T> void drawMultipleIndexed(Collection<Draw<T>> draws, Collection<String> dynamicUniforms, T uniformArgument) {
        this.real().drawMultipleIndexed(draws, dynamicUniforms, uniformArgument);
    }
    //?} else {
    /*@Override
    public <T> void drawMultipleIndexed(Collection<Draw<T>> draws, @Nullable GpuBuffer defaultIndexBuffer, @Nullable IndexType defaultIndexType, Collection<String> dynamicUniforms, T uniformArgument) {
        this.real().drawMultipleIndexed(draws, defaultIndexBuffer, defaultIndexType, dynamicUniforms, uniformArgument);
    }
    *///?}

    @Override
    public void draw(int vertexCount, int instanceCount, int firstVertex, int firstInstance) {
        this.real().draw(vertexCount, instanceCount, firstVertex, firstInstance);
    }

    @Override
    public void multiDraw(IntBuffer drawParameters, int instanceCount, int firstInstance, int drawCount) {
        this.real().multiDraw(drawParameters, instanceCount, firstInstance, drawCount);
    }

    @Override
    public void multiDraw(IntBuffer firstVertices, IntBuffer vertexCounts, int drawCount) {
        this.real().multiDraw(firstVertices, vertexCounts, drawCount);
    }

    @Override
    public void drawIndirect(GpuBufferSlice commands, int drawCount) {
        this.real().drawIndirect(commands, drawCount);
    }

    @Override
    public void close() {
        if (this.closed)
            return;

        RenderPass open = this.real;

        this.real = null;
        this.closed = true;
        MainPassSwap.closed(this);

        if (open != null)
            open.close();
    }
}
//?}
