#version 450
in vec4 vertexColor;
in vec4 overlayColor;
out vec4 fragColor;
void main() { fragColor = vertexColor + interpolateAtCentroid(overlayColor); }
