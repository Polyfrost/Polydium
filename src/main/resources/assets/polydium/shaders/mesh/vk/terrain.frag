// Copyright (C) Cortex and the Nvidium contributors
// SPDX-License-Identifier: LGPL-3.0-only
#version 460

#import <polydium:mesh/vk/scene.glsl>

#ifdef RENDER_FOG
#import <polydium:mesh/terrain/fog.glsl>
#endif

layout(set = 0, binding = 4) uniform sampler2D tex_diffuse;

layout(push_constant) uniform Fog {
    vec4 fogColour;
    vec2 environmentFog;
    vec2 renderFog;
};

layout(location = 0) in Interpolants {
#ifdef RENDER_FOG
    vec2 v_FragDistance;
#endif
    vec2 uv;
    vec4 v_colour;
    flat float alphaCutoff;
};

layout(location = 0) out vec4 fragColor;

vec4 sampleNearest(vec2 uv, vec2 du, vec2 dv, vec2 texelScreenSize) {
    vec2 uvTexelCoords = uv / texelSize;
    vec2 texelCenter = round(uvTexelCoords) - 0.5f;
    vec2 texelOffset = uvTexelCoords - texelCenter;

    texelOffset = (texelOffset - 0.5f) * texelSize / texelScreenSize + 0.5f;
    texelOffset = clamp(texelOffset, 0.0f, 1.0f);

    vec2 uvCorrected = (texelCenter + texelOffset) * texelSize;
    return textureGrad(tex_diffuse, uvCorrected, du, dv);
}

vec4 sampleRGSS(vec2 uv, vec2 du, vec2 dv, vec2 texelScreenSize) {
    float maxTexelSize = max(texelScreenSize.x, texelScreenSize.y);

    float minPixelSize = min(float(texelSize.x), float(texelSize.y));

    float transitionStart = minPixelSize * 1.0;
    float transitionEnd = minPixelSize * 2.0;
    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);

    float duLength = length(du);
    float dvLength = length(dv);
    float minDerivative = min(duLength, dvLength);
    float maxDerivative = max(duLength, dvLength);

    float effectiveDerivative = sqrt(minDerivative * maxDerivative);

    float mipLevelExact = max(0.0, log2(effectiveDerivative / minPixelSize));

    const vec2 offsets[4] = vec2[](
        vec2(0.125, 0.375),
        vec2(-0.125, -0.375),
        vec2(0.375, -0.125),
        vec2(-0.375, 0.125)
    );

    vec4 rgssColor = vec4(0.0);
    for (int i = 0; i < 4; ++i) {
        vec2 sampleUV = uv + offsets[i] * texelSize;
        rgssColor += textureLod(tex_diffuse, sampleUV, mipLevelExact);
    }
    rgssColor *= 0.25;

    vec4 nearestColor = sampleNearest(uv, du, dv, texelScreenSize);

    return mix(nearestColor, rgssColor, blendFactor);
}

void main() {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);
    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    vec4 color = useRGSS() ? sampleRGSS(uv, du, dv, texelScreenSize) : sampleNearest(uv, du, dv, texelScreenSize);
    color *= v_colour;

    if (color.a < alphaCutoff) {
        discard;
    }

    #ifdef RENDER_FOG
    color = _linearFog(color, v_FragDistance, fogColour, environmentFog, renderFog);
    #endif

    fragColor = color;
}
