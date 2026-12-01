// Copyright (C) Cortex and the Nvidium contributors
// SPDX-License-Identifier: LGPL-3.0-only
#define COLOR_SCALE        1.0 / 255.0

#ifdef USE_SODIUM_VERTEX_FORMAT
#import <polydium:mesh/terrain/vertex_format/sodium_vertex_format.glsl>
#else
#import <polydium:mesh/terrain/vertex_format/nvidium_vertex_format.glsl>
#endif

//? if < 26.3 {
/*float getVertexAlphaCutoff(uint v) {
    return (float[](0.0f,0.0001f,0.5f,1.0f))[v];
}
*///?}

vec4 sampleLight(vec2 uv) {
#ifdef OIT_ALPHA_ONLY
    return vec4(1.0);
#else
    return vec4(texture(tex_light, uv).rgb, 1);
#endif
}

vec3 computeMultiplier(Vertex V) {
    vec4 tint = decodeVertexColour(V);
    tint *= sampleLight(decodeLightUV(V));
    tint *= tint.w;
    return tint.xyz;
}