#version 330 core
in vec3 Position;
uniform mat4 vp;
const vec3 center = vec3(0., 17., 0.);
const float radius = 3.55;
out vec3 local;
out vec3 w;
void main() {
    float ang = Position.x * 6.2831853, t = Position.y, k = Position.z;
    vec2 d = vec2(cos(ang), sin(ang));
    float h = sqrt(1. - .79 * .79 * k * k) * radius;
    float foot = min(2.48, 1.49 / max(.01, min(abs(d.x), abs(d.y))));
    float rad = mix(mix(foot, 2.425, smoothstep(0., .15, t)) * k, .79 * k * radius, t * t * (2. - t));
    vec2 xz = d * rad + center.xz;
    w = vec3(xz.x, mix(5.008, center.y - h + .07, t), xz.y);
    local = Position;
    gl_Position = vp * vec4(w, 1.);
}
