package org.polyfrost.polydium.gl;

import org.jspecify.annotations.Nullable;

/**
 * Texture object. The default framebuffer attachments and Minecraft's own textures use it as well.
 */
final class GlTexture {
    final int name;
    /**
     * GL target the texture was first bound to, 0 before that.
     */
    int target;
    long image;
    long allocation;
    /**
     * View of all levels with the format swizzle, for sampling. 0 while incomplete.
     */
    long sampleView;
    /**
     * View of level 0 for attachments, identity swizzle. Other levels go through GLTextures.attachmentView.
     */
    long attachmentView;
    /**
     * VkFormat that the attachment views were made with.
     */
    int attachmentFormat;
    int internalFormat;
    int vkFormat;
    int width;
    int height;
    int depth = 1;
    int levels;
    /**
     * Serial of the last recorded use in the main command buffer. Uploads newer than this can go to the upload buffer.
     */
    long lastUsed;
    /**
     * Sampler matching the texture parameters, rebuilt when {@link #samplerDirty}.
     */
    long sampler;
    boolean samplerDirty = true;
    int minFilter = 0x2702;
    int magFilter = 0x2601;
    int wrapS = 0x2901;
    int wrapT = 0x2901;
    int wrapR = 0x2901;
    int baseLevel;
    int maxLevel = 1000;
    float minLod = -1000f;
    float maxLod = 1000f;
    float lodBias;
    float anisotropy = 1f;
    int compareMode;
    int compareFunc = 0x0203;
    /**
     * Whether shaders read the stencil part, see GL_DEPTH_STENCIL_TEXTURE_MODE.
     */
    boolean stencil;
    /**
     * Whether it can be a render target, which not all of Minecraft's textures can.
     */
    boolean drawable = true;
    final float[] borderColor = new float[4];
    /**
     * Texel buffer source for GL_TEXTURE_BUFFER.
     */
    @Nullable
    GlBuffer texelBuffer;

    /**
     * Storage format, null without storage. {@code format.base()} is the GL base format (GL_ALPHA, GL_RGB, ...).
     */
    PixelFormats.@Nullable Format format;
    /**
     * Array layers, 6 for cube maps.
     */
    int layers = 1;
    /**
     * Bit per level that has been given an image.
     */
    int definedLevels;
    boolean immutable;
    /**
     * Four GL_TEXTURE_SWIZZLE_* values as 3-bit indices: 0..3 = RGBA, 4 = zero, 5 = one.
     */
    int swizzle = PixelFormats.IDENTITY;
    boolean viewDirty = true;
    /**
     * What {@link #sampleView} was made from.
     */
    long viewKey;
    /**
     * Attachment views of the other levels and layers, index {@code level * layers + layer}.
     */
    long @Nullable [] attachmentViews;
    /**
     * {@link Passes#id} of the last pass this was an attachment of.
     */
    int pass;
    /**
     * Whether the backend uses the image too, so that its last use is unknown and the image has to stay.
     */
    boolean shared;
    /**
     * Whether shaders may write to the image.
     */
    boolean storage;
    /**
     * View of an image unit, and what it was made from.
     */
    long imageView, imageViewKey;
    /**
     * Whether a framebuffer may cache facts about the storage.
     */
    boolean attached;
    int texelFormat;
    long texelOffset, texelSize;
    long texelView;
    int texelVersion;

    /**
     * Whether the main command buffer has not used the image yet, so that uploads can go in front of everything.
     */
    boolean unused() {
        return !shared && !viewed && lastUsed < Frames.serial();
    }

    /**
     * Whether other texture objects may show the same image, see glTextureView.
     */
    boolean viewed;
    /**
     * Number of texture objects that show the image, or null when it's the only one.
     */
    int @Nullable [] owners;
    /**
     * Name the backend knows the image by when it's {@link #shared}.
     */
    int hostName;

    GlTexture(int name) {
        this.name = hostName = name;
    }
}
