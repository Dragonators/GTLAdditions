#version 330 core
#moj_import <gtladditions:direction.glsl>

in vec3 local, w;
const vec3 center = vec3(0., 17., 0.);
const vec3 hue = vec3(.15, .697, 1.);
uniform vec3 eye;
uniform float cycle, day;
uniform sampler2D noiseTex;
out vec4 frag;
void main() {
    float f = local.x, t = local.y, k = local.z;
    float hi = pow(max(0., k), 14.);
    vec2 offset = w.xz - center.xz;
    vec2 r = offset / max(length(offset), 1e-6);
    float grazing = max(0., 1. - abs(dot(vec3(r.x, 0., r.y), unitOrZero(eye - w))));
    vec3 n = texture(noiseTex, vec2(f * 2., t * .24 - cycle * 3. + k)).rgb;
    float streak = texture(noiseTex, vec2(f * 3., .125 + t * .014 - cycle + k)).r;
    float threads = pow(clamp((streak - .706) * 8.9, 0., 1.), 3.);
    float pulse = exp(-abs(fract(t * 1.7 - cycle * 7. + k) - .5) * 34.);
    float tail = (1. - smoothstep(.59, .995, t)) * smoothstep(0., .024, t);
    // Fade only the outermost grazing silhouette, keeping the projected column hollow.
    tail *= 1. - hi * smoothstep(.965, 1., grazing);
    float head = .72 + .71 * exp(-t * 4.4);
    float edges = pow(grazing, 2.55);
    float grid = 1. - smoothstep(.0004, .0026, abs(fract(f * 36.) - .5) / 36.);
    float light = (.023 + hi * (.054 + .128 * edges + .154 * threads + .188 * grid) + .041 * threads + .077 * pulse) *
                  (.63 + 1.98 * (n.g - .56));
    light *= 1.7 * head * (1. + .52 * day) * tail;
    vec3 tint = mix(vec3(.074, .625, 1.), hue, smoothstep(.06, .84, t) * .94);
    frag = vec4(tint * light, 0.);
}
