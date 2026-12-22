#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 aClip;
layout(location = 1) in vec2 aUv;
layout(location = 2) in float aAlpha;

layout(location = 0) out vec2 vUv;
layout(location = 1) out float vAlpha;

void main() {
    vUv = aUv;
    vAlpha = aAlpha;
    // Hardware depth test is off (fragment shader checks scene depth via 1/gl_FragCoord.w).
    // Place clip.z linearly so vertices clip cleanly at w = 0.05 and never clip at the far plane.
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    gl_Position = vec4(aClip.xy, aClip.w - 0.05, aClip.w);
    #else
    gl_Position = vec4(aClip.xy, 0.5 * aClip.w - 0.075, aClip.w);
    #endif
}
