package org.polyfrost.polydium.iris.shaderpack;

import org.polyfrost.polydium.iris.gl.texture.InternalTextureFormat;
import org.polyfrost.polydium.iris.gl.texture.PixelFormat;
import org.polyfrost.polydium.iris.gl.texture.PixelType;
import org.polyfrost.polydium.iris.gl.texture.TextureType;

public record ImageInformation(String name, String samplerName, TextureType target, PixelFormat format, InternalTextureFormat internalTextureFormat, PixelType type, int width, int height, int depth, boolean clear, boolean isRelative, float relativeWidth, float relativeHeight) {
}
