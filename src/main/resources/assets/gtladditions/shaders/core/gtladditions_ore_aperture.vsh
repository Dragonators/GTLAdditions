#version 330 core
in vec3 Position;
uniform mat4 vp;
out vec2 vUv;
flat out int bore;
void main() {
    bore = Position.y < 5. ? 1 : 0;
    vUv = Position.xz / (bore == 1 ? 2.45 : 3.55);
    gl_Position = vp * vec4(Position, 1.);
}
