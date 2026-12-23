#version 330

#ifndef ONLY_GLINT
#moj_import <minecraft:light.glsl>
#moj_import <minecraft:sample_lightmap.glsl>
#endif
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

// All of it per instance: the rows of the item's matrix, the colors of its tint layers, overlay, light, and which quads of
// ItemQuads to draw (first, count)
in vec4 RowX;
in vec4 RowY;
in vec4 RowZ;
in vec4 Tint0;
in vec4 Tint1;
in vec4 Tint2;
in vec4 Tint3;
in ivec2 UV1;
in ivec2 UV2;
in ivec2 Quads;

// Six texels per quad, see ItemMesh
uniform isamplerBuffer ItemQuads;

#ifndef ONLY_GLINT
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
#endif

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
#ifndef ONLY_GLINT
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
#endif

out vec2 texCoord0;

// The glint is drawn over the item at exactly its depth
invariant gl_Position;

// Rounded like the bytes the CPU path writes
vec3 roundNormal(vec3 normal) {
    return trunc(clamp(normal, -1.0, 1.0) * 127.0 + sign(normal) * 0.0005) / 127.0;
}

vec4 tint(int slot) {
    return slot == 0 ? Tint0 : slot == 1 ? Tint1 : slot == 2 ? Tint2 : slot == 3 ? Tint3 : vec4(1.0);
}

void main() {
    int corner = gl_VertexID % 4;
    int quad = gl_VertexID / 4;
    // Instances have as many quads as the largest needs; the rest have no area
    bool unused = quad >= Quads.y;
    int texel = (Quads.x + (unused ? 0 : quad)) * 6;
    ivec4 vertex = texelFetch(ItemQuads, texel + (unused ? 0 : corner));
    ivec4 uvs = texelFetch(ItemQuads, texel + 4 + corner / 2);
    vec2 uv = intBitsToFloat(corner % 2 == 0 ? uvs.xy : uvs.zw);
    vec4 modelPosition = vec4(intBitsToFloat(vertex.xyz), 1.0);
    vec3 modelNormal = max(vec3((ivec3(vertex.w) << ivec3(24, 16, 8)) >> 24) / 127.0, -1.0);
    int info = (vertex.w >> 24) & 0xFF;
    vec4 color = tint(info & 7);
    int emission = info >> 3;

    vec3 position = vec3(dot(RowX, modelPosition), dot(RowY, modelPosition), dot(RowZ, modelPosition));

    // The cofactor matrix points normals the same way as the inverse transpose, for any scale
    vec3 cofactorX = cross(RowY.xyz, RowZ.xyz);
    vec3 cofactorY = cross(RowZ.xyz, RowX.xyz);
    vec3 cofactorZ = cross(RowX.xyz, RowY.xyz);
    vec3 normal = vec3(dot(cofactorX, modelNormal), dot(cofactorY, modelNormal), dot(cofactorZ, modelNormal)) * sign(dot(RowX.xyz, cofactorX));
    float normalLength = length(normal);
    normal = roundNormal(normalLength > 0.0 ? normal / normalLength : vec3(0.0));

    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);

    sphericalVertexDistance = fog_spherical_distance(position);
    cylindricalVertexDistance = fog_cylindrical_distance(position);

#ifdef ONLY_GLINT
    texCoord0 = (TextureMat * vec4(uv, 0.0, 1.0)).xy;
#else
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normal, color);
    // As LightCoordsUtil.lightCoordsWithEmission
    lightMapColor = sample_lightmap(Sampler2, emission == 0 ? UV2 : max((UV2 >> 4) & 15, ivec2(emission)) * 16);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = uv;
#endif
}
