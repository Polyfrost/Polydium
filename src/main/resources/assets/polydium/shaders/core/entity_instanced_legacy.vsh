#version 330

#if defined(PER_FACE_LIGHTING) || !defined(NO_CARDINAL_LIGHTING)
#moj_import <minecraft:light.glsl>
#endif
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;
// Which of the model's parts the vertex belongs to
in int Part;
// Per mob: where its parts start in ModelParts
in int FirstPart;

// Three texels per part: the rows of its matrix
uniform samplerBuffer ModelParts;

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

#ifndef NO_OVERLAY
out vec4 overlayColor;
#endif

out vec2 texCoord0;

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

#ifndef EMISSIVE
    lightMapColor = sample_lightmap(Sampler2, UV2);
#endif

#ifndef NO_OVERLAY
    overlayColor = texelFetch(Sampler1, UV1, 0);
#endif

    texCoord0 = UV0;

#ifdef APPLY_TEXTURE_MATRIX
    texCoord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif
}
