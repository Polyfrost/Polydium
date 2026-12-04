// Copyright (C) Cortex and the Nvidium contributors
// SPDX-License-Identifier: LGPL-3.0-only
#version 460

#extension GL_ARB_shading_language_include : enable
#pragma optionNV(unroll all)
#define UNROLL_LOOP
#extension GL_NV_mesh_shader : require
#extension GL_NV_gpu_shader5 : require
#extension GL_NV_bindless_texture : require

#extension GL_KHR_shader_subgroup_basic : require
#extension GL_KHR_shader_subgroup_ballot : require
#extension GL_KHR_shader_subgroup_vote : require

layout(binding = 1) uniform sampler2D tex_light;

#import <polydium:mesh/occlusion/scene.glsl>
#import <polydium:mesh/terrain/vertex_format/vertex_format.glsl>

#ifdef RENDER_FOG
#import <polydium:mesh/terrain/fog.glsl>
#endif

#ifdef TRANSLUCENCY_SORTING_QUADS
vec3 depthPos = vec3(0);
shared float depthBuffers[32];
#endif

layout(local_size_x = 32) in;
layout(triangles, max_vertices=128, max_primitives=64) out;

taskNV in Task {
    vec4 originAndBaseData;
    uint quadCount;
    #ifdef TRANSLUCENCY_SORTING_QUADS
    uint8_t jiggle;
    #endif
    int translucencyIndex;
};

#ifndef USE_NV_FRAGMENT_SHADER_BARYCENTRIC
layout(location=1) out Interpolants {
#ifdef RENDER_FOG
    vec2 v_FragDistance;
#endif
    vec2 uv;
    vec3 v_colour;
} OUT[];
#endif

void emitQuadIndicies() {
    uint primBase = gl_LocalInvocationID.x * 6;
    uint vertexBase = gl_LocalInvocationID.x<<2;
    gl_PrimitiveIndicesNV[primBase+0] = vertexBase+0;
    gl_PrimitiveIndicesNV[primBase+1] = vertexBase+1;
    gl_PrimitiveIndicesNV[primBase+2] = vertexBase+2;
    gl_PrimitiveIndicesNV[primBase+3] = vertexBase+2;
    gl_PrimitiveIndicesNV[primBase+4] = vertexBase+3;
    gl_PrimitiveIndicesNV[primBase+5] = vertexBase+0;
}

void emitVertex(uint vertexBaseId, uint innerId) {
    Vertex V = terrainData[vertexBaseId + innerId];
    uint outId = (gl_LocalInvocationID.x<<2)+innerId;
    vec3 pos = decodeVertexPosition(V)+originAndBaseData.xyz;
    gl_MeshVerticesNV[outId].gl_Position = MVP*vec4(pos,1.0);

#ifndef USE_NV_FRAGMENT_SHADER_BARYCENTRIC
    #ifdef RENDER_FOG
    OUT[outId].v_FragDistance = getFragDistance(pos+subchunkOffset.xyz);
    #endif

    OUT[outId].uv = decodeVertexUV(V);

    vec4 tint = decodeVertexColour(V);
    tint *= sampleLight(decodeLightUV(V));
    tint *= tint.w;
    OUT[outId].v_colour = tint.rgb;
#endif
}

#ifdef TRANSLUCENCY_SORTING_QUADS
void computeDepth(uint vertexBaseId) {
    for (uint innerId = 0; innerId < 4; innerId++) {
        Vertex V = terrainData[vertexBaseId + innerId];
        uint outId = (gl_LocalInvocationID.x<<2)+innerId;
        vec3 pos = decodeVertexPosition(V)+originAndBaseData.xyz;
        vec3 exactPos = pos+subchunkOffset.xyz;
        depthPos += exactPos;
    }
}

void swapQuads(uint idxA, uint idxB) {
    if (idxA == idxB) {
        return;
    }

    Vertex A0 = terrainData[(idxA<<2)+0];
    Vertex A1 = terrainData[(idxA<<2)+1];
    Vertex A2 = terrainData[(idxA<<2)+2];
    Vertex A3 = terrainData[(idxA<<2)+3];
    Vertex B0 = terrainData[(idxB<<2)+0];
    Vertex B1 = terrainData[(idxB<<2)+1];
    Vertex B2 = terrainData[(idxB<<2)+2];
    Vertex B3 = terrainData[(idxB<<2)+3];
    terrainData[(idxA<<2)+0] = B0;
    terrainData[(idxA<<2)+1] = B1;
    terrainData[(idxA<<2)+2] = B2;
    terrainData[(idxA<<2)+3] = B3;
    terrainData[(idxB<<2)+0] = A0;
    terrainData[(idxB<<2)+1] = A1;
    terrainData[(idxB<<2)+2] = A2;
    terrainData[(idxB<<2)+3] = A3;
}

void performTranslucencySort() {
    uint baseQuadPtr = floatBitsToUint(originAndBaseData.w) + (gl_WorkGroupID.x<<5);

    float depth = dot(depthPos, depthPos) * ((1/4.0f)*(1/4.0f));
    depthBuffers[gl_LocalInvocationID.x] = depth;

    if (gl_GlobalInvocationID.x < jiggle) {
        depthBuffers[gl_LocalInvocationID.x] = -9999.0f;
    }

    groupMemoryBarrier();
    memoryBarrier();
    barrier();

    if (gl_LocalInvocationID.x < 16) {
        uint idA = (gl_LocalInvocationID.x<<1);
        uint idB = (gl_LocalInvocationID.x<<1)+1;
        float a = depthBuffers[idA];
        float b = depthBuffers[idB];

        if (a > 0.0001f &&  b > 0.0001f && a < b) {
            swapQuads(idA + baseQuadPtr, idB + baseQuadPtr);
        }
    }
}
#endif

void main() {
    #ifdef TRANSLUCENCY_SORTING_QUADS
    depthBuffers[gl_LocalInvocationID.x] = -99999999.0f;
    #endif
    if ((gl_GlobalInvocationID.x)>=quadCount) {
        return;
    }

    emitQuadIndicies();

    uint id;
    #ifdef TRANSLUCENCY_SORTING_SODIUM
    if (translucencyIndex == -1) {
        id = (floatBitsToUint(originAndBaseData.w) + gl_GlobalInvocationID.x)<<2;
    } else {
        id = (floatBitsToUint(originAndBaseData.w) + translucencyIndexData[translucencyIndex + gl_GlobalInvocationID.x])<<2;
    }
    #else
    id = (floatBitsToUint(originAndBaseData.w) + gl_GlobalInvocationID.x)<<2;
    #endif

    #ifdef TRANSLUCENCY_SORTING_QUADS
    computeDepth(id);
    performTranslucencySort();
    barrier();
    memoryBarrierShared();

    if (gl_GlobalInvocationID.x < jiggle) {
        gl_MeshVerticesNV[(gl_LocalInvocationID.x<<2)+0].gl_Position = vec4(1,1,1,-1);
        gl_MeshVerticesNV[(gl_LocalInvocationID.x<<2)+1].gl_Position = vec4(1,1,1,-1);
        gl_MeshVerticesNV[(gl_LocalInvocationID.x<<2)+2].gl_Position = vec4(1,1,1,-1);
        gl_MeshVerticesNV[(gl_LocalInvocationID.x<<2)+3].gl_Position = vec4(1,1,1,-1);

    } else {
        emitVertex(id, 0);
        emitVertex(id, 1);
        emitVertex(id, 2);
        emitVertex(id, 3);
    }
    #else
    emitVertex(id, 0);
    emitVertex(id, 1);
    emitVertex(id, 2);
    emitVertex(id, 3);
    #endif

    gl_MeshPrimitivesNV[(gl_LocalInvocationID.x<<1)].gl_PrimitiveID = int((id>>2)<<1)|0;
    gl_MeshPrimitivesNV[(gl_LocalInvocationID.x<<1)|1].gl_PrimitiveID = int((id>>2)<<1)|1;

    if (gl_LocalInvocationID.x == 0) {
        gl_PrimitiveCountNV = min(uint(int(quadCount)-int(gl_WorkGroupID.x<<5))<<1, 64);
    }

}