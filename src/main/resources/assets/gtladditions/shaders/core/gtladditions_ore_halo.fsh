#version 330 core
#moj_import <gtladditions:direction.glsl>

in vec3 world;
const vec3 center = vec3(0., 17., 0.);
const vec3 hue = vec3(.15, .697, 1.);
const float radius = 3.55;
uniform vec3 eye;
uniform float day;
out vec4 frag;
void main() {
    vec3 ray = unitOrZero(world - eye), ce = eye - center;
    float distanceAlongRay = -dot(ce, ray);
    if (distanceAlongRay <= 0.) discard;
    vec3 near = ce + ray * distanceAlongRay;
    float d = length(near) / radius - 1.;
    if (d < -.002 || d > .26) discard;
    float h = max(0., d);
    float clipLip = smoothstep(5.01, 5.45, center.y + near.y);
    vec3 light = normalize(vec3(-.74, .65, .16));

    float daylight = .28 + .72 * smoothstep(-.77, .86, dot(normalize(near), light));
    vec3 c = hue * (.61 * exp(-h * 102.) + .27 * exp(-h * 30.) + .124 * exp(-h * 11.));
    c += vec3(.69, .77, .95) * exp(-h * 345.) * .5;
    frag = vec4(c * clipLip * daylight * (1. - smoothstep(.175, .259, h)) * (1. + .12 * day), 0.);
}
