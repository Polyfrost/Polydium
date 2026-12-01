#version 330
//? if >= 26.3 {
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
//?} else if >= 1.21.8 {
/*#moj_import <minecraft:globals.glsl>
*///?}

//? if >= 1.21.8 {
uniform sampler2D InSampler;
uniform sampler2D MainSampler;
//?} else if >= 1.21.4 {
/*uniform sampler2D InSampler;
*///?} else {
/*uniform sampler2D DiffuseSampler;
#define InSampler DiffuseSampler
*///?}

//? if >= 1.21.8 {
layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform BlurConfig {
    vec2 BlurDir;
};
//?} else {
/*uniform vec2 InSize;
uniform vec2 BlurDir;
uniform float Radius;
uniform float Scale;
*///?}

//? if >= 26.3 {
layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;
//?} else {
/*in vec2 texCoord;

out vec4 fragColor;
*///?}

void main() {
    //? if >= 1.21.8 {
    float radius = float(MenuBlurRadius);
    float scale = max(floor(float(textureSize(MainSampler, 0).x) / InSize.x + 0.5), 1.0);
    //?} else {
    /*float radius = Radius;
    float scale = Scale;
    *///?}
    float variance = radius * (radius + 1.0);
    if (scale > 1.0) {
        variance -= scale * scale * 0.25;
    }
    float sigma2 = max(variance, 0.0) / (scale * scale);
    if (sigma2 < 0.01) {
        fragColor = texture(InSampler, texCoord);
        return;
    }

    vec2 texelStep = BlurDir / InSize;
    float falloff = -0.5 / sigma2;
    int extent = int(ceil(3.0 * sqrt(sigma2)));

    vec4 sum = texture(InSampler, texCoord);
    float total = 1.0;
    for (int i = 1; i <= extent; i += 2) {
        float w0 = exp(float(i * i) * falloff);
        float w1 = i + 1 <= extent ? exp(float((i + 1) * (i + 1)) * falloff) : 0.0;
        float weight = w0 + w1;
        float offset = (float(i) * w0 + float(i + 1) * w1) / weight;
        sum += (texture(InSampler, texCoord + texelStep * offset) + texture(InSampler, texCoord - texelStep * offset)) * weight;
        total += 2.0 * weight;
    }
    fragColor = sum / total;
}
