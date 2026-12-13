#version 330 core
in vec3 Position;
in vec3 Flow;
out vec3 world, param;

#moj_import <gtladditions:ore_orbit.glsl>

void main() {
    world = orbital(Position);
    param = Flow;
    gl_Position = vp * vec4(world, 1.);
}
