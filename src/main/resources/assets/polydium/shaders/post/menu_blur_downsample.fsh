#version 330
//? if >= 26.3 {
#extension GL_ARB_separate_shader_objects : require
//?}

//? if >= 1.21.11 {
uniform sampler2D InSampler;
//?} else {
/*uniform sampler2D DiffuseSampler;
#define InSampler DiffuseSampler
*///?}

//? if >= 1.21.11 {
layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
//?} else {
/*uniform vec2 OutSize;
uniform vec2 InSize;
*///?}

//? if >= 26.3 {
layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;
//?} else {
/*in vec2 texCoord;

out vec4 fragColor;
*///?}

void main() {
    vec2 oneTexel = 1.0 / InSize;
    int taps = max(int(InSize.x / OutSize.x + 0.5) / 2, 1);
    float centre = float(taps - 1);
    vec4 sum = vec4(0.0);
    for (int y = 0; y < taps; y++) {
        for (int x = 0; x < taps; x++) {
            sum += texture(InSampler, texCoord + vec2(float(2 * x) - centre, float(2 * y) - centre) * oneTexel);
        }
    }
    fragColor = sum / float(taps * taps);
}
