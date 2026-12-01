// Copyright (C) Cortex and the Nvidium contributors
// SPDX-License-Identifier: LGPL-3.0-only

#ifndef TASK_SECTIONS
#define TASK_SECTIONS 32
#endif
#define NO_SECTION 0xFFFFFFFFu

struct Section {
    ivec4 header;
    ivec4 renderRanges;
    int   tranlucentQuadCount;
    int   translucencyDataIdx;
};

bool sectionEmpty(ivec4 header) {
    header.y &= ~0x1FF<<17;
    return header == ivec4(0);
}

bool sectionHidden(ivec4 header) {
    return (header.y & (1 << 17)) != 0;
}

ivec3 sectionChunk(ivec4 header) {
    ivec3 chunk = ivec3(header.xyz)>>8;
    chunk.y &= 0x1ff;
    chunk.y <<= 32-9;
    chunk.y >>= 32-9;
    return chunk;
}
