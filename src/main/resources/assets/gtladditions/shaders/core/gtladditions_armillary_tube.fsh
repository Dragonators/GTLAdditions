#version 330 core

uniform vec3 CameraLocal;
uniform float Day;

in vec3 localPos;
in vec3 tangent;
in vec3 normal;
in float alpha;
flat in float palette;

out vec4 fragColor;

const vec3 HALO = vec3(0.58, 0.32, 1.00);
const vec3 MID = vec3(0.26, 0.74, 1.00);
const vec3 CORE = vec3(0.90, 0.98, 1.00);

void main() {
    vec3 v = normalize(CameraLocal - localPos);
    vec3 t = normalize(tangent);
    vec3 n = normalize(normal);
    // The view vector projected off the centre line gives the true radial distance across a closed tube from any angle.
    vec3 vp = v - t * dot(v, t);
    float vpLength = length(vp);
    float cosPhi = vpLength > 1e-4 ? clamp(dot(n, vp / vpLength), 0.0, 1.0) : clamp(dot(n, v), 0.0, 1.0);
    float d = sqrt(max(0.0, 1.0 - cosPhi * cosPhi));

    float window = 1.0 - smoothstep(0.45, 1.0, d);
    float outer = exp(-d * d * 3.2) * window;
    float inner = exp(-d * d * 20.0) * window;
    vec3 sheath = palette > 0.5 ? HALO : MID;
    // SCREEN can only brighten a daytime sky, so by day the hot core keeps 30% of the halo hue instead of clipping to white.
    vec3 core = mix(CORE, HALO, 0.30 * Day);
    fragColor = vec4(clamp((sheath * (outer * 0.85) + core * (inner * 0.98)) * alpha, 0.0, 1.0), 1.0);
}
