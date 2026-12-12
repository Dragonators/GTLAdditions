// T6. Linear interpolation in the display colour space of the scene target.
const vec3 feedLow = vec3(124.0, 124.0, 146.0) / 255.0;
const vec3 feedHigh = vec3(244.0, 241.0, 223.0) / 255.0;
const vec3 throat = vec3(246.0, 248.0, 255.0) / 255.0;
const vec3 lowA = vec3(80.0, 171.0, 169.0) / 255.0;
const vec3 highA = vec3(193.0, 255.0, 243.0) / 255.0;
const vec3 lowB = vec3(150.0, 153.0, 191.0) / 255.0;
const vec3 highB = vec3(242.0, 244.0, 255.0) / 255.0;
const vec3 wireFeed = vec3(218.0, 213.0, 219.0) / 255.0;
const vec3 wireA = vec3(142.0, 228.0, 220.0) / 255.0;
const vec3 wireB = vec3(204.0, 216.0, 255.0) / 255.0;
const vec3 flakeFeed = vec3(216.0, 204.0, 208.0) / 255.0;
const vec3 flakeA = vec3(155.0, 237.0, 229.0) / 255.0;
const vec3 flakeB = vec3(211.0, 222.0, 255.0) / 255.0;
const vec3 flash = vec3(255.0, 249.0, 243.0) / 255.0;
const vec3 amber = vec3(255.0, 175.0, 92.0) / 255.0;
const vec3 celadon = vec3(62.0, 218.0, 206.0) / 255.0;
const vec3 iolite = vec3(166.0, 134.0, 250.0) / 255.0;
uniform sampler2D silk;
float purity(float u, float lane) {
    return step(.5, lane) * smoothstep(.207, .312, u) * (1. - smoothstep(.61, .865, u));
}
float waist(float u, float v) {
    float z = (u - .219) / .026;
    return exp(-z * z) * (1. - smoothstep(.39, .98, abs(v)));
}
vec3 fraction(vec3 raw, vec3 a, vec3 b, float u, float lane) {
    return mix(raw, lane < 1.5 ? a : b, purity(u, lane));
}
// T6: optically thin oxide on silver. Broad domains and fine folds share
// the advected material coordinates, including on the embedded crystals.
vec3 coating(vec3 silver, float u, float v, float lane, float sheen) {

    vec2 st = vec2(u - cycle, .41 * v + lane * .372 + .13);
    vec3 fold = textureLod(silk, st, 1.35).rgb;
    vec3 pool = textureLod(silk, vec2(st.x + cycle * 2. + .287, st.y * .52 + .213), 3.35).rgb;
    float thickness = clamp(.88 * fold.r + .46 * (pool.g - .5) + .12 * fold.g, 0., 1.);
    vec3 weights = vec3(thickness) - vec3(.285, .50, .715);
    weights = exp(-weights * weights * 55.);
    weights /= dot(weights, vec3(1.));
    vec3 oxide = amber * weights.x + celadon * weights.y + iolite * weights.z;
    float amount = (.87 + .115 * pool.r + .015 * fold.b) * (1. - purity(u, lane));
    float lum = dot(silver, vec3(.27, .56, .17));
    vec3 film = oxide * clamp(lum / .757, .51, 1.18);
    return mix(silver, film, amount * (1. - .184 * sheen));
}
