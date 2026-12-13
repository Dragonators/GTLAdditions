uniform sampler2D SceneHandMask;
uniform int SceneHandMaskEnabled;
bool sceneHandOccluded(vec2 pixel) {
    if (SceneHandMaskEnabled == 0) return false;
    ivec2 coord = clamp(ivec2(pixel), ivec2(0), textureSize(SceneHandMask, 0) - 1);
    return texelFetch(SceneHandMask, coord, 0).r > 0.5;
}
