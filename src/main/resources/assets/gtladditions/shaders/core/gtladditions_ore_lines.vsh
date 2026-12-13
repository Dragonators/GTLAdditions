#version 330 core
in vec3 Position;
in vec3 Flow;
in vec4 Facet;
in float Side;
out vec3 dye;
out vec2 par;

#moj_import <gtladditions:ore_orbit.glsl>

#moj_import <gtladditions:ore_palette.glsl>

void main() {
    vec4 c = project(Position), b = project(Position + Flow * .001);
    vec2 delta = (b.xy * c.w - c.xy * b.w) * pixels;
    vec2 side = vec2(-delta.y, delta.x) / max(length(delta), .0000001);
    float scale = radius * pixels.y * length(vec3(vp[0][1], vp[1][1], vp[2][1])) * .5 / max(.01, c.w);
    float w = clamp(abs(scale) * .0013, .37, 8.);
    // Cap extrusion in world units so distant lines stay in the orbit bounds.
    float extent = min(4. * w + 1., scale * .38 / radius);
    c.xy += side * extent * 2. * Side * c.w / pixels;
    gl_Position = c;
    float lane = Facet.x, u = Facet.y, v = Facet.z;
    float ph = abs(fract(u * 4. - 5. * cycle) - .5);
    float pulse = .56 + .59 * exp(-ph * 14.) + 1.62 * exp(-ph * 72.);
    vec3 ink = fraction(coating(wireFeed, u, v, lane, .65), wireA, wireB, u, lane);
    ink = mix(ink, throat, .72 * waist(u, v));
    dye = ink * Facet.w * pulse * clamp(sqrt(abs(scale) * .0013 / .52), .54, 1.18);
    par = vec2(Side * (4. * w + 1.), w);
}
