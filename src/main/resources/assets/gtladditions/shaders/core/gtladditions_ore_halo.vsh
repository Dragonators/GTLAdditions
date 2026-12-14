#version 330 core
in vec3 Position;
uniform mat4 vp;
const vec3 center = vec3(0., 17., 0.);
const float radius = 3.55;
out vec3 world;
void main() {
    world = center + Position * (radius * 1.265);
    gl_Position = vp * vec4(world, 1.);
}
