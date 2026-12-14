#version 330 core

in vec3 Position;
uniform float population;
uniform vec3 eye;
uniform sampler2D clothPath;
out vec2 q;
flat out vec3 metal;
flat out vec3 shape;

#moj_import <gtladditions:direction.glsl>
#moj_import <gtladditions:ore_orbit.glsl>

#moj_import <gtladditions:ore_palette.glsl>

const float TAU = 6.283185307;

// Each ID has a fixed rank in the draw prefix. Permute the material lanes independently.
uint hash(uint x) {
    x ^= x >> 16;
    x *= 0x7feb352du;
    x ^= x >> 15;
    x *= 0x846ca68bu;
    return x ^ (x >> 16);
}
float randomUnit(uint x) {
    return float(hash(x) >> 8) * (1. / 16777216.);
}
void main() {
    uint tag = uint(gl_InstanceID) * 11u;
    int index = (gl_InstanceID * 7919 + 37) % 39000;
    float lane = index < 16000 ? 0. : (index < 28000 ? 1. : 2.);
    float v = .5 + .444 * (randomUnit(tag + 1u) * 2. - 1.) * (.52 + .48 * randomUnit(tag + 2u));
    float height = .012 * (randomUnit(tag + 3u) + randomUnit(tag + 4u) + randomUnit(tag + 5u) + randomUnit(tag + 6u) - 2.);
    vec4 facet = vec4(randomUnit(tag + 7u), randomUnit(tag + 8u), randomUnit(tag + 9u), randomUnit(tag + 10u));
    float seed = facet.x, spin = facet.y;
    float u = fract(randomUnit(tag) + cycle), a = TAU * u;
    // Position and both partial derivatives from the same four knots of the silk mesh.
    ivec2 size = textureSize(clothPath, 0);
    int rows = size.y / 3;
    vec2 grid = vec2(v * float(size.x - 1), u * float(rows - 1));
    // At the last knot, interpolate the last cell with weight one, within this lane.
    ivec2 localCell = clamp(ivec2(grid), ivec2(0), ivec2(size.x - 2, rows - 2));
    vec2 w = clamp(grid - vec2(localCell), 0., 1.);
    ivec2 cell = localCell + ivec2(0, int(lane) * rows);
    vec3 p0 = texelFetch(clothPath, cell, 0).xyz, p1 = texelFetchOffset(clothPath, cell, 0, ivec2(1, 0)).xyz;
    vec3 p2 = texelFetchOffset(clothPath, cell, 0, ivec2(0, 1)).xyz,
         p3 = texelFetchOffset(clothPath, cell, 0, ivec2(1, 1)).xyz;
    vec3 row0 = mix(p0, p1, w.x), row1 = mix(p2, p3, w.x);
    vec3 point = mix(row0, row1, w.y);
    vec3 tangent = unitOrZero(row1 - row0);
    vec3 crossFlow = mix(p1 - p0, p3 - p2, w.y);
    vec3 normal = unitOrZero(cross(tangent, crossFlow));
    vec3 radial = unitOrZero(cross(normal, tangent));
    point += normal * height;
    vec3 pw = orbital(point);
    vec3 look = unitOrZero(eye - pw);
    vec3 L = normalize(vec3(-.822, .62, -.021));
    vec3 halfV = unitOrZero(look + L);
    float roll = TAU * (spin + cycle * (1. + floor(4. * seed))) + .63 * sin(a + seed * 37.);
    vec3 longAxis = unitOrZero(tangent + radial * (seed - .5) * 1.56 + normal * .31 * sin(roll));
    vec3 side = unitOrZero(cross(normal, longAxis));
    vec3 planeNormal = unitOrZero(cross(longAxis, side));
    vec3 flake = planeNormal * cos(roll) + side * sin(roll);
    vec3 shortAxis = cross(longAxis, flake);
    float facing = abs(dot(flake, look));
    float slope = dot(halfV, shortAxis), groove = dot(halfV, longAxis);
    float blaze = exp(-slope * slope * 99. - groove * groove * 6.4);
    float glint = blaze * blaze;
    float y = v * 2. - 1.;
    vec3 ore = coating(flakeFeed, u, y, lane, facet.z);
    vec3 body = fraction(ore, flakeA, flakeB, u, lane);
    body = mix(body, throat, waist(u, y) * .65);
    vec3 shine = coating(flash, u, y, lane, 1.);
    metal = mix(body, shine, min(1., blaze * .52 + facet.z * .122));
    float incidence = .34 + .66 * abs(dot(flake, L));
    float power = (.447 + 1.21 * blaze + glint * 1.93) * incidence * (.58 + .57 * facing);
    power *= 1.13 + 1.34 * blaze;
    vec4 c = vp * vec4(pw, 1.);
    vec4 b = vp * vec4(pw + longAxis * .04, 1.);
    vec2 projected = (b.xy * c.w - c.xy * b.w) * pixels;
    float d2 = dot(projected, projected);
    vec2 d = d2 > 1e-12 ? projected * inversesqrt(d2) : vec2(1., 0.);
    float zoom = pixels.y * .5 * length(vec3(vp[0][1], vp[1][1], vp[2][1])) / max(.001, c.w);
    float lenPx = zoom * radius * (.0011 + .0084 * facet.z * facet.z) * 1.24;
    float major = clamp(lenPx, .54, 3.45);
    float minor = clamp(major * mix(.105, .55, facet.w) * (.38 + .59 * facing), .38, 1.43);
    shape = vec3(major, minor, power * clamp(lenPx, .245, 1.));
    q = Position.xy * (shape.xy + .92 + vec2(glint * 2.7));
    vec2 delta = d * q.x + vec2(-d.y, d.x) * q.y;
    delta *= min(1., zoom * clamp(pw.y - 5.01, 0., .38) / max(length(delta), 1e-6));
    float fade = smoothstep(0., 1., (population - float(gl_InstanceID)) / (.125 * 39000.));
    c.xy += delta * fade * 2. * c.w / pixels;
    gl_Position = c;
}
