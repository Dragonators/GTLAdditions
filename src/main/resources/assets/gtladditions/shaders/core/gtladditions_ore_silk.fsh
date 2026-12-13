#version 330 core
#moj_import <gtladditions:direction.glsl>

in vec3 world, param;
uniform vec3 eye;
uniform float cycle, day;
uniform sampler2D noiseTex;
out vec4 frag;

#moj_import <gtladditions:ore_palette.glsl>

float packet(float a, float k) {
    float d = (fract(a) - .5) * k;
    return exp(-d * d);
}
float cosineToView() {
    vec3 c = cross(dFdx(world), dFdy(world));
    float c2 = dot(c, c);
    return c2 > 1e-12 ? abs(dot(c * inversesqrt(c2), unitOrZero(eye - world))) : 0.;
}
// The colour of a dense plume must survive the bright sky. Flat optical
// response in the core, low-opacity emission in the falloff.
vec4 matter(vec3 tint, float thickness, float extra) {
    float a = 1. - exp(-thickness);
    return vec4(tint * (a + extra * (1. - .45 * day)), a);
}

void main() {
    float u = param.x, v = param.y * 2. - 1., lane = param.z;
    float winding = cosineToView();
    float bend = smoothstep(.194, .353, u) * (1. - smoothstep(.57, .87, u));
    float axial = u - cycle;
    float z = v * .41 + lane * .372 + .13;
    vec3 wide = texture(silk, vec2(axial, z)).rgb;
    vec3 drift = texture(noiseTex, vec2(axial * 2. - cycle, z * .69)).rgb;
    float fibre = v + .081 * (wide.r - .5) + .106 * (drift.g - .73);
    vec3 fine = texture(silk, vec2(axial * 3. + cycle, fibre * .65 + .55 * lane)).rgb;
    float edge = 1. - smoothstep(.47, .995, abs(v));
    float tuft = pow(clamp(wide.g * .78 + fine.b * .51, 0., 1.), 3.);
    float fold = pow(clamp(wide.r + .245 * (fine.g - .5), .045, 1.), 1.61);
    float streak = pow(clamp(wide.b * .56 + fine.g * .56, 0., 1.), 6.);
    float sheen = clamp(fold * .83 + tuft * .35 + streak * .45, 0., 1.);
    vec3 raw = coating(mix(feedLow, feedHigh, sheen), u, v, lane, sheen);
    vec3 tint = fraction(raw, mix(lowA, highA, wide.g), mix(lowB, highB, wide.r), u, lane);
    float w = lane < .5 ? 1. - .34 * bend : (.56 + .48 * bend);
    float viewFade = (.42 + .58 * smoothstep(0., .22, winding)) * (.89 + .38 * (1. - winding));
    float density = (.15 + 1.79 * fold + .53 * tuft + 1.78 * streak) * w * edge * viewFade;
    density *= .8 + .24 * packet(3. * u - cycle * 4. + lane * .15, 5.);
    float glow = edge * w * (.041 + .187 * fold + .56 * streak) * viewFade;
    // A continuous moving waist in the material, without any wire hoops.
    float pinch = waist(u, v);
    float breath = .68 + .22 * cos(6.283185307 * cycle * 7.) + .10 * packet(5. * u - 9. * cycle, 8.);
    tint = mix(tint, throat, pinch * .8);
    frag = matter(tint, density * .772 + .41 * pinch, glow * .72 + .23 * pinch * breath);
}
