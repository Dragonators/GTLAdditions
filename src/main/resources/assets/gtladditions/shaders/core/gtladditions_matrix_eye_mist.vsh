#version 330 core

in vec3 Position;

void main() {
    gl_Position = vec4(Position.xy, 0., 1.);
}
