#version 330 core

in vec2 q;
flat in vec3 metal;
flat in vec3 shape;
uniform float day;
out vec4 frag;
void main() {
    vec2 p = abs(q) / shape.xy;
    float sd = (p.x + p.y - 1.) * shape.y;
    float diamond = 1. - smoothstep(-.5, .5, sd);
    float plane = q.y < 0. ? .78 : 1.;
    float fire = exp(-.26 * p.x * p.x - .34 * p.y * p.y) * max(0., shape.z - .57);
    float energy = diamond * plane * shape.z + .36 * fire;
    if (day > .5) {
        float a = 1. - exp(-energy * 1.82);
        frag = vec4(metal * (a + .066 * fire), a);
    } else
        frag = vec4(min(vec3(1.), metal * energy), 0.);
}
