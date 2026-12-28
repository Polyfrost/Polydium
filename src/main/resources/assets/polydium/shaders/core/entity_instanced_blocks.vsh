#version 330

#if defined(PER_FACE_LIGHTING) || !defined(NO_CARDINAL_LIGHTING)
#moj_import <minecraft:light.glsl>
#endif
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
// x: which of the model's parts the vertex belongs to
in ivec2 UV1;
in vec3 Normal;

// First the number of vectors per mob. Then for each mob its color, overlay and light, and the three rows of each part's matrix.
layout(std140) uniform ModelParts {
    uvec4 ModelData[1024];
};

#ifndef NO_OVERLAY
uniform sampler2D Sampler1;
#endif

#ifndef EMISSIVE
uniform sampler2D Sampler2;
#endif

out float sphericalVertexDistance;
out float cylindricalVertexDistance;

#ifdef PER_FACE_LIGHTING
out vec4 vertexPerFaceColorBack;
out vec4 vertexPerFaceColorFront;
#else
out vec4 vertexColor;
#endif

#ifndef EMISSIVE
out vec4 lightMapColor;
#endif

out vec4 overlayColor;

out vec2 texCoord0;

// Layers of one mob share a surface but not a pipeline, and have to land on the same depth
invariant gl_Position;

// Rounded like the bytes the CPU path writes
vec3 roundNormal(vec3 normal) {
    return trunc(clamp(normal, -1.0, 1.0) * 127.0 + sign(normal) * 0.0005) / 127.0;
}

void main() {
    int mob = 1 + gl_InstanceID * int(ModelData[0].x);
    uvec4 mobData = ModelData[mob];
    vec4 Color = vec4((uvec4(mobData.x) >> uvec4(0u, 8u, 16u, 24u)) & 255u) / 255.0;
    int row = mob + 1 + UV1.x * 3;
    vec4 rowX = uintBitsToFloat(ModelData[row]);
    vec4 rowY = uintBitsToFloat(ModelData[row + 1]);
    vec4 rowZ = uintBitsToFloat(ModelData[row + 2]);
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

#ifndef EMISSIVE
    ivec2 lightCoords = ivec2(mobData.z & 65535u, mobData.z >> 16u);
#ifdef SMOOTH_LIGHTMAP
    lightMapColor = texture(Sampler2, clamp((lightCoords / 256.0) + 0.5 / 16.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)));
#else
    lightMapColor = texelFetch(Sampler2, lightCoords / 16, 0);
#endif
#endif

#ifdef NO_OVERLAY
    overlayColor = vec4(1.0);
#else
    overlayColor = texelFetch(Sampler1, ivec2(mobData.y & 65535u, mobData.y >> 16u), 0);
#endif

    texCoord0 = UV0;

#ifdef APPLY_TEXTURE_MATRIX
    texCoord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif
}
