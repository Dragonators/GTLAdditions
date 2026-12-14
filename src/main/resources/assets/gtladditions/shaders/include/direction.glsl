vec3 unitOr(vec3 v, vec3 other) {
    float squared = dot(v, v);
    return squared > 1e-12 ? v * inversesqrt(squared) : other;
}

vec3 unitOrZero(vec3 v) {
    return unitOr(v, vec3(0.0));
}
