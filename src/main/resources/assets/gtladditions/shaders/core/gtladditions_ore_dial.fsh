#version 330 core

in vec2 q;
uniform float bearing, day;
out vec4 frag;
const float tau = 6.283185307;
float gaussian(float v) {
    return exp(-v * v);
}
float stroke(float d, float w, float aa) {
    float a = sqrt(w * w + .29 * aa * aa);
    return gaussian(d / a) * w / a;
}
void main() {
    float r = length(q), a = r > 0. ? atan(q.y, q.x) : 0.;
    float aa = clamp(fwidth(r), .002, .16);
    float aaSide = clamp(length(fwidth(q)), .002, .12);
    // The 36 marks are in stationary azimuth space. Only the luminous cursor moves.
    float div = a * 36. / tau, major = 1. - step(.1, abs(mod(floor(div + .5) + 3., 6.) - 3.));
    float td = (fract(div + .5) - .5) * (tau / 36.) * r;
    float ticks = stroke(td, .022 + .009 * major, aaSide) * smoothstep(2.772 - .184 * major, 2.839 - .184 * major, r) *
                  (1. - smoothstep(3.17, 3.22, r));
    float outer = stroke(r - 3.32, .021, aa), inner = stroke(r - 2.295, .019, aa);
    float rails = outer + .84 * inner + .38 * stroke(r - 3.229, .013, aa) + .27 * stroke(r - 2.412, .012, aa);
    float along = atan(sin(a - bearing), cos(a - bearing));
    float comet = gaussian(along / .574);
    float band = (.48 * gaussian((r - 2.625) / .114) + .77 * stroke(r - 2.626, .034, aa)) * comet;
    float cursor = stroke(along * r, .04, aaSide) * smoothstep(2.35, 2.48, r) * (1. - smoothstep(3.30, 3.39, r));
    cursor += .71 * gaussian(along / .057) * gaussian((r - 3.32) / .103);
    float halo =
        .16 * gaussian((r - 3.32) / .084) + .16 * gaussian((r - 2.295) / .095) + .14 * gaussian((r - 2.63) / .29) * comet;
    float base = (1.03 * rails + 1.29 * ticks * (.91 + .47 * comet) + 1.37 * halo) * (1. + .18 * day);
    band *= 1.38;
    vec3 cyan = mix(vec3(.12, .769, 1.), vec3(.049, .636, .925), day);
    vec3 col = cyan * base + vec3(.27, .87, 1.) * band + mix(vec3(.81, 1., 1.), vec3(1., .857, .54), .12) * cursor;
    float fade = smoothstep(2.174, 2.265, r) * (1. - smoothstep(3.381, 3.502, r));
    frag = vec4(col * fade, clamp(.34 * base + .36 * band + .68 * cursor, 0., .98) * fade);
}
