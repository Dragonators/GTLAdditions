#version 330 core

in vec3 Position;
in vec3 FacetNormal;
in vec4 EdgeDistance;
in vec4 FacetData;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 Model;

out vec3 localPos;
out vec3 localNormal;
out vec3 worldPos;
out vec3 worldNormal;
out vec4 edgeDistance;
flat out vec4 facetData;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    localPos = Position;
    localNormal = FacetNormal;
    worldPos = (Model * vec4(Position, 1.0)).xyz;
    worldNormal = mat3(Model) * FacetNormal;
    edgeDistance = EdgeDistance;
    facetData = FacetData;
}
