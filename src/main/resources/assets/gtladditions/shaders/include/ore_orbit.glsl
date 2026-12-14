uniform mat4 vp;
uniform vec2 pixels;
uniform float cycle;
const float radius = 3.55;
const vec3 center = vec3(0., 17., 0.);
vec3 orbital(vec3 p) {
    float r = max(length(p), 1e-5);
    return center + p * (mix(radius, 5.055, clamp((r - 1.) / .46, 0., 1.)) / r);
}
vec4 project(vec3 p) {
    return vp * vec4(orbital(p), 1.);
}
