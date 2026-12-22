#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform PreloadMarkerParams {
    vec4 CamPosTan;
    vec4 CamRightAsp;
    vec4 CamUpPad;
    vec4 CamFwdPad;
    vec4 ColourInt;
};

layout(location = 0) in float vGlow;
layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = vec4(ColourInt.xyz * vGlow * ColourInt.w, 1.0);
}
