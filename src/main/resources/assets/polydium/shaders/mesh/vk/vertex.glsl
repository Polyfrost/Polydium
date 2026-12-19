// Copyright (C) Cortex and the Nvidium contributors
// SPDX-License-Identifier: LGPL-3.0-only
struct Vertex {
    uint xy;
    uint zLight;
    uint uv;
    uint color;
};

const uint TEXTURE_BITS         = 15u;
const uint TEXTURE_MAX_COORD    = 1u << TEXTURE_BITS;
const uint TEXTURE_MAX_VALUE    = TEXTURE_MAX_COORD - 1u;

const float VERTEX_SCALE = 32.0 / 65536.0;
const float VERTEX_OFFSET = -8.0;

vec3 decodeVertexPosition(Vertex v) {
    return vec3(uvec3(v.xy & 0xFFFFu, v.xy >> 16, v.zLight & 0xFFFFu)) * VERTEX_SCALE + VERTEX_OFFSET;
}

vec2 decodeVertexUV(Vertex v) {
    uvec2 uv = uvec2(v.uv & 0xFFFFu, v.uv >> 16);
    vec2 raw = vec2(uv & TEXTURE_MAX_VALUE) / float(TEXTURE_MAX_COORD);
    vec2 bias = mix(vec2(-1.0), vec2(1.0), bvec2(uv >> TEXTURE_BITS));
    return (bias * texCoordShrink) + raw;
}

vec2 decodeLightUV(Vertex v) {
    return vec2((v.zLight >> 16) & 0xFFu, v.zLight >> 24) / 256.0;
}

vec4 decodeVertexColour(Vertex v) {
    uvec4 c = (uvec4(v.color) >> uvec4(0u, 8u, 16u, 24u)) & uvec4(0xFFu);
    c.a |= 3u;
    return vec4(c) / 255.0;
}

#ifndef LOW_ALPHA_CUTOFF
#define LOW_ALPHA_CUTOFF 0.0001
#endif

float decodeAlphaCutoff(Vertex v) {
    return float[](0.0, LOW_ALPHA_CUTOFF, 0.5, 1.0)[(v.color >> 24) & 3u];
}
