// Copyright (C) Cortex and the Nvidium contributors
// SPDX-License-Identifier: LGPL-3.0-only
#version 460
#extension GL_EXT_mesh_shader : require

layout(early_fragment_tests) in;

layout(std430, set = 0, binding = 4) buffer SectionVisibility {
    uint sectionVisibility[];
};

layout(location = 0) flat in uint primPayload;

void main() {
    sectionVisibility[primPayload>>8] = primPayload&0xFFu;
}
