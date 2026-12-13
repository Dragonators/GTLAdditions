#version 330 core
in vec3 Position;
uniform mat4 vp;

out vec2 q;
void main() {
    q = Position.xz;
    gl_Position = vp * vec4(Position, 1.);
}
