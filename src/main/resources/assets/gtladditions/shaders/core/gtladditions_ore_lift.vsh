#version 330 core
in vec3 Position;
uniform mat4 vp;
const vec3 center = vec3(0., 17., 0.);
const float radius = 3.55;
const vec3 hue = vec3(.15, .697, 1.);
uniform float cycle, day, population;
uniform vec2 pixels;
out vec3 light;
out vec2 q;
float hash(float x) {
    return fract(52.9829189 * fract(x * .06711056));
}
void main() {
    float tag = float(gl_InstanceID), a = hash(tag) * 6.2831853, k = .4 + .59 * hash(tag + 431.42);
    float t = fract(hash(tag * 13.529) + cycle * (3. + floor(hash(tag * 2.6) * 4.)));
    vec2 d = vec2(cos(a), sin(a));
    float r0 = min(2.475, 1.49 / max(.01, min(abs(d.x), abs(d.y))));
    float r = mix(mix(r0, 2.425, smoothstep(0., .15, t)), .79 * radius, t * t * (2. - t)) * k;
    vec2 xz = d * r + center.xz;
    float y = mix(5.008, center.y - radius * sqrt(1. - .79 * .79 * k * k), t);
    vec4 c = vp * vec4(xz.x, y, xz.y, 1.);
    gl_Position = c;
    float v = hash(tag * 7.376);
    float size = clamp((.014 + .063 * v * v) * pixels.y * .5 / max(c.w, .01), 1., 18.);
    q = Position.xy;
    float fade = smoothstep(0., 1., (population - tag) / (.125 * 1800.));
    gl_Position.xy += q * size * fade * c.w / pixels;
    light = mix(vec3(.3, .87, 1.), hue, t) * (.16 + .81 * v) * smoothstep(.0, .08, t) * (1. - smoothstep(.69, 1., t)) *
            (.53 + day * .34);
}
