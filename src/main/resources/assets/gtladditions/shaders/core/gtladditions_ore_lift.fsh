#version 330 core

in vec3 light;
in vec2 q;
out vec4 frag;
void main() {
    frag = vec4(light * exp(-5.4 * dot(q, q)) * (1. - smoothstep(.72, .99, dot(q, q))), 0.);
}
