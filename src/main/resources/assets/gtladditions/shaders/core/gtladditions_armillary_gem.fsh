#version 330 core

#moj_import <gtladditions:heart_scene_hand.glsl>

// Positions are pole-local (+Y away from the ring centre); world space is camera-relative, so the eye is the origin.
uniform vec3 CameraLocal;
uniform float Pass;
uniform float Day;
uniform float Time;

in vec3 localPos;
in vec3 localNormal;
in vec3 worldPos;
in vec3 worldNormal;
in vec4 edgeDistance;
flat in vec4 facetData;

out vec4 fragColor;

const vec3 DEEP = vec3(0.16, 0.06, 0.40);
const vec3 HALO = vec3(0.58, 0.32, 1.00);
const vec3 MID = vec3(0.26, 0.74, 1.00);
const vec3 CORE = vec3(0.90, 0.98, 1.00);
const vec3 RIM = vec3(0.78, 0.66, 1.00);
const vec3 SUN = vec3(-0.3482, 0.8457, -0.3980);
const float TAU = 6.2831853;

// Obelisk body: half extents + centre y of the refracted-ray exit ellipsoid, and the axial wick (radius, heart radius, span).
const float BODY_ALPHA = 0.28;
const vec4 BOUND = vec4(1.06, 2.65, 1.06, 0.975);
const float WICK_RADIUS = 0.12;
const float HEART_RADIUS = 0.34;
const float WICK_STRENGTH = 0.80;
const vec3 WICK_SPAN = vec3(-0.9, 2.7, 0.35);

float lineMask(float e, float w, float footprint) {
    float fw = max(footprint, 1e-5);
    // Sub-pixel lines fade out instead of aliasing into a chalky wireframe at a distance.
    return (1.0 - smoothstep(w, w + fw * 1.5, e)) * clamp(w / fw, 0.12, 1.0);
}

vec3 envMap(vec3 r) {
    vec3 keyA = normalize(vec3(-0.55, 0.50, -0.67));
    vec3 keyB = normalize(vec3(0.78, 0.15, 0.60));
    vec3 keyC = normalize(vec3(0.10, -0.35, 0.93));
    vec3 night = mix(DEEP * 0.30, HALO * 0.42, smoothstep(-0.3, 1.0, r.y));
    night += MID * 1.05 * pow(max(dot(r, keyA), 0.0), 10.0);
    night += HALO * 0.95 * pow(max(dot(r, keyB), 0.0), 7.0);
    night += CORE * 0.30 * pow(max(dot(r, keyC), 0.0), 24.0);
    vec3 ground = mix(DEEP, vec3(0.30, 0.28, 0.40), 0.55);
    vec3 day = mix(ground, vec3(0.70, 0.82, 1.0), smoothstep(-0.20, 0.30, r.y));
    day += vec3(0.20, 0.16, 0.10) * exp(-abs(r.y - 0.05) * 10.0);
    day += HALO * 0.45 * pow(max(dot(r, keyB), 0.0), 7.0);
    day += MID * 0.30 * pow(max(dot(r, keyA), 0.0), 10.0);
    return mix(night, day, Day);
}

float exitDistance(vec3 o, vec3 d) {
    vec3 ob = (o - vec3(0.0, BOUND.w, 0.0)) / BOUND.xyz;
    vec3 db = d / BOUND.xyz;
    float a = dot(db, db);
    float b = dot(ob, db);
    float h = b * b - a * (dot(ob, ob) - 1.0);
    return h < 0.0 ? 0.0 : max((-b + sqrt(h)) / a, 0.0);
}

vec3 wickGlow(vec3 o, vec3 d, float len) {
    vec3 heartCentre = vec3(0.0, WICK_SPAN.z, 0.0);
    float th = clamp(dot(heartCentre - o, d), 0.0, len);
    vec3 hv = o + d * th - heartCentre;
    float dxz = dot(d.xz, d.xz);
    float t = dxz > 1e-6 ? clamp(-dot(o.xz, d.xz) / dxz, 0.0, len) : 0.0;
    vec3 pc = o + d * t;
    float rr = length(pc.xz);
    float span = smoothstep(WICK_SPAN.x - 0.25, WICK_SPAN.x + 0.35, pc.y) * (1.0 - smoothstep(WICK_SPAN.y - 0.35, WICK_SPAN.y + 0.25, pc.y));
    float wick = exp(-rr * rr / (WICK_RADIUS * WICK_RADIUS)) * span;
    float heart = exp(-dot(hv, hv) / (HEART_RADIUS * HEART_RADIUS));
    // Over a bright sky the hot core would clip to white; by day it keeps the sheath and aura hue.
    vec3 hot = mix(CORE, mix(MID, HALO, 0.35), 0.55 * Day);
    return (MID * wick * 0.75 + hot * (wick * wick * 0.55 + heart * 0.95) + HALO * heart * 0.45) * WICK_STRENGTH;
}

vec4 emissive(vec3 n, vec3 v, float edge) {
    float facing = clamp(dot(n, v), 0.0, 1.0);
    vec3 c = mix(HALO, MID, 0.25 + 0.60 * facetData.x) * (0.50 + 0.55 * facing);
    c = mix(c, CORE, pow(facing, 5.0) * 0.75);
    c += CORE * edge * 0.6;
    return vec4(min(c, vec3(1.0)), 1.0);
}

vec4 metal(vec3 n, vec3 v, float edge, float rr, vec2 widths) {
    float ndv = clamp(dot(n, v), 0.0, 1.0);
    vec3 r = reflect(-v, n);
    float dif = max(dot(n, SUN), 0.0);
    vec3 c = mix(vec3(0.050, 0.046, 0.075), vec3(0.11, 0.10, 0.15), Day) * (0.45 + 1.1 * dif);
    c += envMap(r) * (0.16 + 0.50 * pow(1.0 - ndv, 3.0));
    c += vec3(1.0, 0.97, 1.0) * pow(max(dot(r, SUN), 0.0), 70.0) * 0.55;
    float tag = facetData.y;
    if (tag > 0.5 && tag < 1.5) {
        float pulse = 0.75 + 0.25 * sin(Time * 2.2);
        c = mix(c, MID * 0.95 + CORE * 0.10, 0.80 * pulse);
    } else if (tag > 1.5) {
        // tag 2: socket-top dial scale (72 minor / 12 major ticks).
        float ang = rr > 0.0 ? atan(localPos.z, localPos.x) : 0.0;
        float arcWidth = widths.x, radialWidth = widths.y;
        vec2 periods = TAU / vec2(72.0, 12.0);
        vec2 distances = abs(fract(ang / periods + 0.5) - 0.5) * periods * rr;
        float tick = max(lineMask(distances.x, 0.010, arcWidth) * smoothstep(1.60-radialWidth, 1.60, rr),
                         lineMask(distances.y, 0.020, arcWidth) * smoothstep(1.42-radialWidth, 1.42, rr))
                   * (1.0 - smoothstep(1.80, 1.80+radialWidth, rr));
        float rings = max(lineMask(abs(rr - 1.36), 0.010, radialWidth), lineMask(abs(rr - 1.83), 0.008, radialWidth));
        float sweep = pow(0.5 + 0.5 * cos(ang + Time * 0.9), 28.0);
        c = mix(c, MID * (0.85 + 0.6 * sweep) + CORE * 0.25 * sweep, max(tick, rings) * 0.92);
        c += HALO * sweep * 0.10;
    }
    c += mix(RIM, HALO, 0.4) * edge * 0.45;
    return vec4(c, 1.0);
}

vec4 glassBack(vec3 n, vec3 v, float edge) {
    vec3 inner = -n;
    float ndv = clamp(dot(inner, v), 0.0, 1.0);
    float a = BODY_ALPHA * 0.42 + pow(1.0 - ndv, 2.0) * 0.16;
    vec3 c = mix(DEEP, HALO, 0.30 + 0.25 * facetData.x) * a * mix(0.75, 1.15, Day);
    c += envMap(reflect(-v, inner)) * 0.10 * (1.0 - 0.4 * Day);
    c += mix(RIM, MID, 0.5) * edge * mix(0.12, 0.08, Day);
    return vec4(c, clamp(a, 0.0, 0.85));
}

vec4 glassFront(vec3 n, vec3 v, float edge) {
    float ndv = clamp(dot(n, v), 0.0, 1.0);
    float fr = pow(1.0 - ndv, 3.0);
    vec3 r = reflect(-v, n);
    float sd = max(dot(r, SUN), 0.0);
    float glint = pow(sd, 240.0) * 2.6 + pow(sd, 28.0) * 0.22;
    // Day reflections keep a violet cast so grazing facets do not wash out to sky white.
    vec3 envTint = mix(vec3(1.0), HALO * 1.15, 0.30 * Day);

    vec3 rdL = normalize(localPos - CameraLocal);
    vec3 nL = normalize(localNormal);
    vec3 tr = refract(rdL, nL, 0.93);
    if (dot(tr, tr) < 1e-4) tr = rdL;
    float len = exitDistance(localPos, tr);
    float thick = clamp(len / (2.0 * BOUND.y), 0.0, 1.0);

    float aBody = BODY_ALPHA * (0.55 + 0.65 * thick) * mix(1.0, 1.45, Day);
    vec3 acc = mix(DEEP, HALO, mix(0.20, 0.40, Day) + 0.25 * facetData.x) * aBody * mix(0.85, 1.10, Day);
    float a = aBody;
    // Brilliance: one internal bounce off a per-facet back facet, so neighbouring facets flash differently as the gem turns.
    vec3 tw = refract(-v, n, 0.80);
    vec3 bn = normalize(vec3(sin(facetData.x * 41.0), cos(facetData.x * 23.0) * 0.6, sin(facetData.x * 17.0 + 1.3)));
    vec3 bd = reflect(tw, bn);
    float spark = pow(max(dot(bd, SUN), 0.0), 48.0);
    acc += (envMap(bd) * envTint * mix(0.30, 0.16, Day) + CORE * spark * mix(0.55, 0.30, Day)) * (1.0 - fr);
    float fire = 0.5 + 0.5 * cos(TAU * (facetData.x * 3.7 + dot(nL, rdL) * 1.9));
    acc += mix(HALO, MID, smoothstep(0.15, 0.85, fire)) * (0.06 + 0.12 * fr) * (1.0 - 0.45 * Day);
    acc += wickGlow(localPos, tr, len) * mix(1.0, 0.55, Day);

    float aSurface = clamp(0.07 + 0.80 * fr, 0.0, 0.9);
    acc = (envMap(r) * envTint + glint) * aSurface + acc * (1.0 - aSurface);
    a = aSurface + a * (1.0 - aSurface);
    acc += mix(RIM, CORE, 0.35) * edge * (0.12 + 0.55 * fr + 0.35 * glint) * mix(1.0, 0.7, Day);
    return vec4(acc, clamp(a, 0.0, 1.0));
}

void main() {
    vec3 n = normalize(worldNormal);
    vec3 v = normalize(-worldPos);
    vec4 fw = max(fwidth(edgeDistance), vec4(1e-5));
    vec4 width = vec4(facetData.w);
    vec4 lines = (1.0 - smoothstep(width, width + 1.5 * fw, edgeDistance)) * clamp(width / fw, 0.12, 1.0);
    float edge = max(max(lines.x, lines.y), max(lines.z, lines.w));
    float rr = length(localPos.xz);
    vec2 tangent = rr > 0.0 ? vec2(-localPos.z, localPos.x) / rr : vec2(0.0);
    float arcWidth = abs(dot(dFdx(localPos.xz), tangent)) + abs(dot(dFdy(localPos.xz), tangent));
    float radialWidth = max(fwidth(rr), 1e-5);
    float kind = facetData.z;
    if (kind > 1.5) {
        fragColor = emissive(n, v, edge);
    } else if (kind > 0.5) {
        fragColor = metal(n, v, edge, rr, vec2(arcWidth, radialWidth));
    } else if (Pass < 0.5) {
        fragColor = glassBack(n, v, edge);
    } else {
        fragColor = glassFront(n, v, edge);
    }
    // After the material: derivatives are undefined once a neighbour has been discarded.
    if (sceneHandOccluded(gl_FragCoord.xy)) discard;
}
