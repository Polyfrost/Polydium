#version 330
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
flat in int flags;
in vec2 arr[3];
in float fogDist;
out vec4 fragColor;
void main() {
    vec4 c = vertexColor * lightMapColor;
    c.rgb = mix(overlayColor.rgb, c.rgb, overlayColor.a);
    c.r += float(flags) + arr[1].x + fogDist;
    fragColor = c;
}
