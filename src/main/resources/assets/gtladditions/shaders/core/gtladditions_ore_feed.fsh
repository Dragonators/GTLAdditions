#version 330 core
#moj_import <gtladditions:direction.glsl>

in vec3 w, n;
in vec2 uv;
flat in int layer;
flat in float bias;
uniform vec3 eye;

const vec3 feed = vec3(-3., 6., 3.);
const vec3 axis = vec3(-1., 1., 1.) * .577350269;
uniform float cycle, day;
uniform sampler2D noiseTex;
out vec4 frag;
const float tau = 6.283185307;
float curve(float x) {
    return exp(-x * x);
}
float packet(float x, float freq) {
    return curve((fract(x) - .5) * freq);
}
void main() {
    float u = uv.x, v = uv.y;
    vec3 normal = unitOrZero(n);
    vec3 view = unitOrZero(eye - w);
    float breathe = .5 + .5 * cos(tau * (cycle * 6. + bias));
    float edge = abs(dot(normal, view));
    // Recover the actual transverse coordinate, even for a foreshortened tube.
    vec3 tx = dFdx(w) * dFdy(v) - dFdy(w) * dFdx(v);
    vec3 t = tx / max(length(tx), 1e-10);
    vec3 transverse = view - t * dot(t, view);
    float f = clamp(dot(normal, transverse) / max(length(transverse), .0001), 0., 1.);
    float d2 = 1. - f * f;
    float fine = exp(-13. * d2) * smoothstep(.0, .34, f);
    float jacket = exp(-2.55 * d2) * smoothstep(.0, .41, f);
    vec3 ice = vec3(.121, .767, 1.), white = vec3(.766, .96, 1.);
    vec3 color = ice;
    float power = 0.;
    float cloud = texture(noiseTex, vec2(v * 3. + cycle, 1.8 * u - 4. * cycle)).g;
    if (layer == 1) {
        // The longitudinal coordinate follows the paraboloid, then bends up the annular throat.
        float rim = smoothstep(.0, .048, u) * (1. - smoothstep(.906, 1., u));
        float phase = 3.72 * u - 9. * cycle;
        float core = packet(phase, 32.), tail = packet(phase, 8.);
        float radial = packet(18. * v + .10 * cos(u * tau), 15.);
        float fringe = packet(phase + .16, 40.) * (.5 + .5 * cos(tau * (3. * v + cycle)));
        float wave = core * .49 + .26 * tail + .21 * packet(phase - .105, 53.) + .164 * fringe;
        power = (wave + .038 + .061 * radial) * rim * (1. - .49 * smoothstep(.57, .68, u)) * (.73 + .31 * edge) *
                clamp(1. + 2.6 * (cloud - .732), .65, 1.32);
        color = mix(ice, white, .44 * core);
    } else if (layer == 2) {
        float pulse = packet(u * 2. - 7. * cycle, 10.);
        power = (.039 + .18 * pow(max(0., 1. - edge), 1.5) + .119 * pulse) * (.76 + .24 * breathe) * (1. - smoothstep(.78, 1., u));
        power *= smoothstep(.046, .61, edge);
        color = mix(ice, white, edge * .43);
    } else if (layer == 3) {
        power = (.66 + .34 * breathe) * pow(max(0., 1. - u), 1.31) * (.72 * jacket + .89 * fine);
        color = white;
    } else if (layer == 4) {
        float signal = packet(1.8 * u + 8. * cycle, 9.);
        power = (.10 + .67 * signal) * (.62 * jacket + .39 * fine) * smoothstep(.0, .095, u) * (1. - smoothstep(.86, 1., u));
    }
    // Keep the translucent contours legible against the three feed blocks at grazing views.
    if (layer == 1) {
        vec3 front = feed;
        vec3 shaft = axis;
        float clearance = 100.;
        for (int i = 0; i < 3; i++) {
            vec3 part = front - float(i) * 1.732050808 * shaft;
            clearance = min(clearance, length(cross(part - eye, view)));
        }
        power *= mix(.052, 1., smoothstep(.615, .927, clearance));
    }
    float a = 1. - exp(-max(0., power) * (1.04 + day * .57));
    vec3 tint = mix(color, color * vec3(.63, .907, 1.), day * .45);
    frag = vec4(tint * a * (1.35 - .24 * day), a * (.52 + .43 * day));
}
