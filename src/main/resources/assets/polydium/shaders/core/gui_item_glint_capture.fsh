#version 330

in vec2 glintCoord;

out vec4 fragColor;

// 12 bits per axis of the wrapped glint UV, alpha marks the pixel as glinted
void main() {
    ivec2 uv = min(ivec2(fract(glintCoord) * 4096.0), ivec2(4095));
    fragColor = vec4(uv.x >> 4, (uv.x & 15) << 4 | uv.y >> 8, uv.y & 255, 255) / 255.0;
}
