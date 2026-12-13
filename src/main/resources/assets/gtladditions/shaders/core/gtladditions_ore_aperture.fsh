#version 330 core

in vec2 vUv;
flat in int bore;
uniform float day, cycle;

const vec3 uColorA = vec3(.16, .78, 1.), uColorB = vec3(.75, .96, 1.);
out vec4 fragColor;

const float turn30 = 6.283185307;
float rippleGain(float phase) {
    return smoothstep(0., .115, phase) * (1. - smoothstep(.115, .895, phase));
}
float ripple(float r, float phase) {
    float d = abs(r - phase);
    float core = exp(-d * d * 1390.);
    float haze = exp(-d * d * 135.);
    return rippleGain(phase) * (.84 * core + .22 * haze) * (1. - smoothstep(.805, .93, r));
}
float boreLight(float r, float a, float cycle) {
    float p = fract(cycle * 10.);
    float wave = ripple(r, p) + ripple(r, fract(p + .5));
    float teeth = smoothstep(.931, .996, cos(12. * a + turn30 * 3. * cycle)) * smoothstep(.44, .80, r);
    float base = .34 * exp(-r * 4.2) + .30 * exp(-abs(r - .48) * 62.) + .46 * exp(-abs(r - .817) * 65.) + .31 * teeth;
    return (base + .79 * wave) * (1. - smoothstep(.815, .93, r));
}
float rimLight(float r, float a, float cycle) {
    float mark = exp(-abs(r - .8) * 30.) * .75 * smoothstep(.45, 1., cos(a * 2. - turn30 * 4. * cycle));
    float ticks = .65 * smoothstep(.88, .99, cos(a * 36.)) * (1. - smoothstep(0., .05, abs(r - .86)));
    float value = exp(-abs(r - .92) * 44.) + .8 * exp(-abs(r - .68) * 48.) + ticks + mark;
    return value * smoothstep(.52, .6, r) * (1. - smoothstep(.934, .989, r));
}
void main() {
    float r = length(vUv), dayB = 1. + .22 * day;
    float ang = dot(vUv, vUv) > 1e-12 ? atan(vUv.y, vUv.x) : 0.;

    if (bore == 1) {
        float em = .85 * boreLight(r, ang, cycle);
        fragColor = vec4(mix(uColorA, uColorB, .39) * dayB * em, em * .18);
    } else {
        float em = min(rimLight(r, ang, cycle) * .74, 1.15);
        float mark = .75 * smoothstep(.45, 1., cos(ang * 2. - turn30 * 4. * cycle)) * exp(-abs(r - .8) * 30.);
        fragColor = vec4(mix(uColorA, uColorB, mark) * dayB * em, em * .16);
    }
}
