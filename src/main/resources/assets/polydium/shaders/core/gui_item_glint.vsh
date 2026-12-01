#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 glintCoord;
layout(location = 1) out vec4 atlasCoord;
layout(location = 2) out vec3 glintScale;

// Position.z carries the blit's colour bytes, UV0 the glint UV and Color the 16-bit packed atlas UV
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    glintCoord = UV0;
    atlasCoord = Color;
    int tint = int(Position.z);
    // Blending by SRC_COLOR squares this, so the added light scales by the colour itself
    glintScale = sqrt(vec3((tint >> 16) & 255, (tint >> 8) & 255, tint & 255) / 255.0);
}
