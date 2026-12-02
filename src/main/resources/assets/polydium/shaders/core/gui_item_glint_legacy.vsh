#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 glintCoord;
out vec4 atlasCoord;
out vec3 glintScale;

// Position.z carries the blit's colour bytes, UV0 the glint UV and Color the 16-bit packed atlas UV
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    glintCoord = UV0;
    atlasCoord = Color;
    int tint = int(Position.z);
    // Blending by SRC_COLOR squares this, so the added light scales by the colour itself
    glintScale = sqrt(vec3((tint >> 16) & 255, (tint >> 8) & 255, tint & 255) / 255.0);
}
