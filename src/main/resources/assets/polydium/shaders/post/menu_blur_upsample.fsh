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

//? if >= 26.3 {
layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;
//?} else {
/*in vec2 texCoord;

out vec4 fragColor;
*///?}

void main() {
    fragColor = texture(InSampler, texCoord);
}
