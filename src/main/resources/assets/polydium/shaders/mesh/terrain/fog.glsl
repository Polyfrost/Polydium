float meshFogValue(float distance, vec2 range) {
    if (distance <= range.x) {
        return 0.0;
    } else if (distance >= range.y) {
        return 1.0;
    }
    return (distance - range.x) / (range.y - range.x);
}

vec4 _linearFog(vec4 fragColor, vec2 fragDistance, vec4 fogColor, vec2 environmentFog, vec2 renderFog) {
    float fogValue = max(meshFogValue(fragDistance.y, environmentFog), meshFogValue(fragDistance.x, renderFog));
    return vec4(mix(fragColor.rgb, fogColor.rgb, fogValue * fogColor.a), fragColor.a);
}

vec2 getFragDistance(vec3 position) {
    return vec2(max(length(position.xz), abs(position.y)), length(position));
}
