#version 330

in vec4 Position;

//? if < 1.21.11 {
/*uniform vec2 OutSize;
*///?}

out vec2 texCoord;

void main() {
    //? if >= 1.21.11 {
    vec2 uv = Position.xy;
    //?} else {
    /*vec2 uv = Position.xy / OutSize;
    *///?}
    gl_Position = vec4(uv * 2.0 - 1.0, 0.2, 1.0);
    texCoord = uv;
}
