#version 330

#moj_import <minecraft:globals.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
#ifdef CAPTURED
uniform sampler2D Sampler2;
#endif

in vec2 glintCoord;
in vec4 atlasCoord;
in vec3 glintScale;

out vec4 fragColor;

void main() {
    vec4 bytes = atlasCoord * 255.0;
    vec2 atlas = vec2(bytes.r * 256.0 + bytes.g, bytes.b * 256.0 + bytes.a) / 65535.0;
#ifdef CAPTURED
    // Sampler2 holds the unscrolled glint UV the foil had at this pixel, glintCoord the scroll
    vec4 captured = texture(Sampler2, atlas);
    if (captured.a < 0.5) {
        discard;
    }
    ivec3 bits = ivec3(captured.rgb * 255.0 + 0.5);
    vec2 unscrolled = (vec2(bits.r << 4 | bits.g >> 4, (bits.g & 15) << 8 | bits.b) + 0.5) / 4096.0;
    vec4 glint = textureLod(Sampler1, unscrolled + glintCoord, 0.0);
#else
    vec4 glint = texture(Sampler1, glintCoord);
#endif
    if (glint.a < 0.1 || texture(Sampler0, atlas).a < 0.1) {
        discard;
    }
    fragColor = vec4(glint.rgb * glintScale * GlintAlpha, glint.a);
}
