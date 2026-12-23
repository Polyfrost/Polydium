#version 330
#extension GL_ARB_separate_shader_objects : require

#if defined(PER_FACE_LIGHTING) || !defined(NO_CARDINAL_LIGHTING)
#include <minecraft:light.glsl>
#endif
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:sample_lightmap.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;
// Which of the model's parts the vertex belongs to
layout(location = 6) in int Part;
// Per mob: where its parts start in ModelParts
layout(location = 7) in int FirstPart;

// Three texels per part: the rows of its matrix
uniform samplerBuffer ModelParts;

#if !defined(NO_OVERLAY) && !defined(OIT_ALPHA_ONLY)
uniform sampler2D Sampler1;
#endif

#if !defined(EMISSIVE) && !defined(OIT_ALPHA_ONLY)
uniform sampler2D Sampler2;
#endif

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;

#ifdef PER_FACE_LIGHTING
layout(location = 2) out vec4 vertexPerFaceColorBack;
layout(location = 3) out vec4 vertexPerFaceColorFront;
#else
layout(location = 2) out vec4 vertexColor;
#endif

#ifndef EMISSIVE
layout(location = 4) out vec4 lightMapColor;
#endif

#ifndef NO_OVERLAY
layout(location = 5) out vec4 overlayColor;
#endif

layout(location = 6) out vec2 texCoord0;
#ifdef GLINT
layout(location = 7) out vec2 texCoordGlint;
#endif

// Layers of one mob share a surface but not a pipeline, and have to land on the same depth
invariant gl_Position;

// Rounded like the bytes the CPU path writes
vec3 roundNormal(vec3 normal) {
    return trunc(clamp(normal, -1.0, 1.0) * 127.0 + sign(normal) * 0.0005) / 127.0;
}

void main() {
    int row = (FirstPart + Part) * 3;
    vec4 rowX = texelFetch(ModelParts, row);
    vec4 rowY = texelFetch(ModelParts, row + 1);
    vec4 rowZ = texelFetch(ModelParts, row + 2);
    vec4 modelPosition = vec4(Position, 1.0);
    vec3 position = vec3(dot(rowX, modelPosition), dot(rowY, modelPosition), dot(rowZ, modelPosition));

    // The cofactor matrix points normals the same way as the inverse transpose, for any scale
    vec3 cofactorX = cross(rowY.xyz, rowZ.xyz);
    vec3 cofactorY = cross(rowZ.xyz, rowX.xyz);
    vec3 cofactorZ = cross(rowX.xyz, rowY.xyz);
    vec3 normal = vec3(dot(cofactorX, Normal), dot(cofactorY, Normal), dot(cofactorZ, Normal)) * sign(dot(rowX.xyz, cofactorX));
    float normalLength = length(normal);
    normal = roundNormal(normalLength > 0.0 ? normal / normalLength : vec3(0.0));

    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);

    sphericalVertexDistance = fog_spherical_distance(position);
    cylindricalVertexDistance = fog_cylindrical_distance(position);

#ifdef PER_FACE_LIGHTING
    vec2 light = minecraft_compute_light(Light0_Direction, Light1_Direction, normal);
    vertexPerFaceColorBack = minecraft_mix_light_separate(-light, Color);
    vertexPerFaceColorFront = minecraft_mix_light_separate(light, Color);
#elif defined(NO_CARDINAL_LIGHTING)
    vertexColor = Color;
#else
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normal, Color);
#endif

#if !defined(EMISSIVE) && !defined(OIT_ALPHA_ONLY)
    lightMapColor = sample_lightmap(Sampler2, UV2);
#endif

#if !defined(NO_OVERLAY) && !defined(OIT_ALPHA_ONLY)
    overlayColor = texelFetch(Sampler1, UV1, 0);
#endif

    texCoord0 = UV0;

#ifdef APPLY_TEXTURE_MATRIX
    texCoord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif

#ifdef GLINT
    texCoordGlint = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif
}
