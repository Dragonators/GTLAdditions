#version 330 core
#moj_import <gtladditions:direction.glsl>
#moj_import <gtladditions:heart_scene_hand.glsl>
in vec3 world;
const vec3 center = vec3(0., 17., 0.);
const float radius = 3.55;
const vec3 hue = vec3(.15, .697, 1.);
uniform vec3 eye;
uniform sampler2D terrain, clouds;
uniform float cycle, day;
const float oceanTilt = -.39;
out vec4 frag;
const float TAU = 6.283185307;
mat2 turn(float a) {
    return mat2(cos(a), sin(a), -sin(a), cos(a));
}
vec2 uv(vec3 n) {
    float longitude = dot(n.xz, n.xz) > 1e-12 ? atan(n.x, n.z) : 0.;
    return vec2(longitude / TAU + .5, acos(clamp(n.y, -1., 1.)) * 2. / TAU);
}
vec4 sphere(sampler2D m, vec2 p) {
    vec2 dx = dFdx(p), dy = dFdy(p);
    dx.x -= round(dx.x);
    dy.x -= round(dy.x);
    return textureGrad(m, p, dx, dy);
}
float grn(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(.06711056, .00583715))));
}
void main() {
    // Evaluate the normal at the ray's entry point so the longitudes stay smooth across the coarse triangles.
    vec3 v = unitOrZero(eye - world);
    vec3 delta = eye - center;
    vec3 nearest = delta - v * dot(delta, v);
    float chord = sqrt(max(0., radius * radius - dot(nearest, nearest)));
    vec3 n = (nearest + v * chord) / radius;

    vec3 sun = normalize(vec3(-.822, .62, -.021));
    float mu = chord / radius, inc = dot(n, sun);
    float lit = smoothstep(-.19, .15, inc) * pow(max(0., inc + .1), .49);
    float oneMinusMu = max(0., 1. - mu);
    float rim = pow(oneMinusMu, 4.7);
    vec3 q = n;

    q.xy = turn(oceanTilt) * q.xy;
    q.xz = turn((cycle + .32) * TAU) * q.xz;
    vec2 u = uv(q);
    vec4 a = sphere(terrain, u);
    vec2 cu = u + vec2(.128 + .019 * sin(cycle * TAU), .0);
    vec3 m = sphere(clouds, cu).rgb;
    // Thin high cirrus drifts relative to the main cloud deck.
    float high = sphere(clouds, cu + vec2(.13 + .04 * cos(cycle * TAU), .025)).b;
    float cloud = smoothstep(.49, .94, m.x + .22 * (m.y - .5) + .08 * (high - .48));
    float shadow = smoothstep(.45, .93, sphere(clouds, cu + vec2(-.002, .002)).x);
    float l = a.a;
    float dusk = 1. - smoothstep(-.35, .23, inc);
    float cloudRelief = clamp(m.y * 1.46 + .12, .32, 1.19);
    vec3 col;
    // Ocean wash: Europa's scarps under two moving levels of mineral vapour.
    float land = smoothstep(.533, .58, a.r + .10 * a.g);
    vec3 sea = mix(vec3(.015, .076, .165), vec3(.042, .451, .573), smoothstep(.08, .54, a.r));
    vec3 rock = mix(vec3(.21, .42, .435), vec3(.835, .85, .739), smoothstep(.32, .92, a.r + .16 * (a.g - .5)));
    rock += vec3(.15, .046, -.057) * (a.b - .48) * 1.65;
    vec3 base = mix(sea, rock, land) * (.58 + .74 * a.g);
    base *= 1. - shadow * .38;
    base = mix(base, vec3(.85, .978, 1.) * cloudRelief, cloud * .93);
    col = base * (.064 + lit * .907) + vec3(.009, .043, .086);
    float edge = exp(-abs(a.r - .515) * 19.);
    col += vec3(.94, .54, .17) * dusk * (.044 + l * 2.6) * edge * (1. - .65 * cloud);
    col += vec3(.018, .36, .6) * exp(-abs(inc) * 7.) * (.5 + .34 * m.b);
    // Sun scattering has no reflection vector. A coloured limb fades into the outer shell.
    float sunward = .26 + .77 * smoothstep(-.72, .92, inc);
    col += hue * (pow(oneMinusMu, 2.6) * .39 + rim * .78 + pow(oneMinusMu, 15.) * .55) * sunward;
    col += hue * (.017 + day * .026);
    col += vec3(.64, .84, 1.) * pow(oneMinusMu, 22.) * .31;
    col += vec3((grn(gl_FragCoord.xy) - .5) / 240.);
    // A continuous, colour-preserving shoulder avoids clipping the sunward limb.
    float peak = max(col.r, max(col.g, col.b));
    if (peak > .79) col *= (.79 + .21 * (1. - exp(-4.76 * (peak - .79)))) / peak;
    if (sceneHandOccluded(gl_FragCoord.xy)) discard;
    frag = vec4(col, 1.);
}
