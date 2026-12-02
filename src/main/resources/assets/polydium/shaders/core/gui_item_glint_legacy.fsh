#version 330

#moj_import <minecraft:globals.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

in vec2 glintCoord;
in vec4 atlasCoord;
in vec3 glintScale;

out vec4 fragColor;

void main() {
    vec4 bytes = atlasCoord * 255.0;
    vec2 atlas = vec2(bytes.r * 256.0 + bytes.g, bytes.b * 256.0 + bytes.a) / 65535.0;
    vec4 glint = texture(Sampler1, glintCoord);
    if (glint.a < 0.1 || texture(Sampler0, atlas).a < 0.1) {
        discard;
    }
    fragColor = vec4(glint.rgb * glintScale * GlintAlpha, glint.a);
}
