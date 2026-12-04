// Copyright (C) Cortex and the Nvidium contributors
// SPDX-License-Identifier: LGPL-3.0-only
#import <polydium:mesh/vk/section.glsl>

#ifndef TERRAIN_BUFFERS
#define TERRAIN_BUFFERS 1
#define QUADS_PER_BUFFER 0xFFFFFFFFu
#endif

#ifndef MESH_INVOCATIONS
#define MESH_INVOCATIONS 32
#endif
#ifdef LOCAL_VERTEX_OUTPUT
#define MESH_QUADS (MESH_INVOCATIONS / 4)
#else
#define MESH_QUADS (MESH_INVOCATIONS / 2)
#endif

layout(std140, set = 0, binding = 0) uniform SceneData {
    mat4 MVP;
    ivec4 chunkPosition;
    vec4 subchunkOffset;
    vec2 screenSize;
    vec2 texCoordShrink;
    vec2 texelSize;
    uint flags;
    uint regionCount;
};

bool useRGSS() {
    return (flags&2u)!=0u;
}

struct TerrainTask {
    uvec4 binStarts[TASK_SECTIONS];
    uvec4 binOffsets[TASK_SECTIONS];
    ivec4 originBuffer[TASK_SECTIONS];
    uint quadCount[TASK_SECTIONS];
    uint groupEnd[TASK_SECTIONS];
};

struct RasterTask {
    uint base;
    uint sectionCount;
};
