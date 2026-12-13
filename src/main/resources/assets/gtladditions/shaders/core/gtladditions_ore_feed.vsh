#version 330 core
in vec3 Position;
in vec3 Flow;
in vec4 Facet;
uniform mat4 vp;
out vec3 w, n;
out vec2 uv;
flat out int layer;
flat out float bias;
void main() {
    w = Position;
    n = Flow;
    uv = Facet.xy;
    layer = int(Facet.z + .5);
    bias = Facet.w;
    gl_Position = vp * vec4(w, 1.);
}
