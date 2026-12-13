#version 330 core

in vec3 dye;
in vec2 par;
uniform float day;
out vec4 frag;
void main() {
    float q = abs(par.x) / max(.51, par.y);
    float line = exp(-1.6 * q * q), glow = exp(-.17 * q * q);
    vec3 energy = dye * (line + .195 * glow) * (1. + .27 * day);
    if (day > .5) {
        float e = max(energy.r, max(energy.g, energy.b));
        float alpha = 1. - exp(-e * 1.18);
        frag = vec4(energy / max(e, .0001) * alpha, alpha);
    } else
        frag = vec4(min(vec3(.98), energy), 0.);
}
