// Degenerate tangents and coincident eye positions have no preferred direction.
vec3 unitOrZero(vec3 v) {
    float squared = dot(v, v);
    return squared > 1e-12 ? v * inversesqrt(squared) : vec3(0.);
}
