#version 330 core

in vec3 Position;
in vec3 Tangent;
in vec3 TubeNormal;
in vec4 TubeData;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float Time;

out vec3 localPos;
out vec3 tangent;
out vec3 normal;
out float alpha;
flat out float palette;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    localPos = Position;
    tangent = Tangent;
    normal = TubeNormal;
    // TubeData: base alpha, wave phase, animation (0 steady, 1 meridian travelling wave, 2 crown breathing), palette.
    float wave = TubeData.z > 1.5 ? 0.92 + 0.08 * sin(Time * 2.4) : (TubeData.z > 0.5 ? 0.82 + 0.20 * sin(TubeData.y * 5.5 - Time * 2.5) : 1.0);
    alpha = TubeData.x * wave;
    palette = TubeData.w;
}
