#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 aPosGlow; // xyz = aPos, w = aGlow

layout(std140) uniform PreloadMarkerParams {
    vec4 CamPosTan;     // xyz = uCamPos, w = uTanHalfFov
    vec4 CamRightAsp;   // xyz = uCamRight, w = uAspect
    vec4 CamUpPad;      // xyz = uCamUp
    vec4 CamFwdPad;     // xyz = uCamForward
    vec4 ColourInt;     // xyz = uColour, w = uIntensity
};

layout(location = 0) out float vGlow;

void main() {
    vec3 rel = aPosGlow.xyz - CamPosTan.xyz;
    float z = dot(rel, CamFwdPad.xyz);
    if (z < 0.05) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        vGlow = 0.0;
        return;
    }
    float invZ = 1.0 / (z * CamPosTan.w);
    vec2 ndc = vec2(dot(rel, CamRightAsp.xyz) * invZ / CamRightAsp.w, dot(rel, CamUpPad.xyz) * invZ);
    gl_Position = vec4(ndc, 0.0, 1.0);
    vGlow = aPosGlow.w;
}
