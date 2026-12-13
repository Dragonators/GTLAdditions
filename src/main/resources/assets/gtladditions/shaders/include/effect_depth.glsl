uniform sampler2D SceneDepth;
uniform vec2 SceneViewport;

// Layer coordinates include the offset of a cropped viewport. Edge helper fragments can lie outside the scene.
float effectDepth(vec2 pixel) {
    ivec2 coord = ivec2(pixel - SceneViewport);
    return texelFetch(SceneDepth, clamp(coord, ivec2(0), textureSize(SceneDepth, 0) - 1), 0).r;
}
