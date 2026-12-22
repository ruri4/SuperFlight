#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform AbThrusterParams {
    mat4 uProj;
    vec4 T0;  // xyz=uCamPos, w=uScale
    vec4 T1;  // xyz=uCamRight, w=uMach
    vec4 T2;  // xyz=uCamUp, w=uReveal
    vec4 T3;  // xyz=uCamForward, w=uTime
    vec4 T4;  // xyz=uOrigin, w=uLight
    vec4 T5;  // xyz=uRight, w=float(uUseTex)
    vec4 T6;  // xyz=uUp, w=float(uUseDepth)
    vec4 T7;  // xyz=uAxis, w=float(uWire)
    vec4 T8;  // xyz=uLightDir, w=0
    vec4 T9;  // xyz=uSkyDir, w=0
    vec4 T10; // xyz=uTint, w=0
    vec4 T11; // xy=uScreen, zw=0
    vec4 T12; // xyz=uBodyA, w=0
    vec4 T13; // xyz=uBodyB, w=0
    vec4 T14; // xyz=uLegA, w=0
    vec4 T15; // xyz=uLegB, w=0
};

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aSmooth;
layout(location = 3) in vec2 aUv;
layout(location = 4) in float aKind;

layout(location = 0) out vec3 vNormal;
layout(location = 1) out vec3 vSmooth;
layout(location = 2) out vec3 vModel;
layout(location = 3) out vec2 vUv;
layout(location = 4) out float vKind;
layout(location = 5) out vec3 vLocal;
layout(location = 6) out vec3 vWorld;

void main() {
    vec3 uCamPos = T0.xyz;
    float uScale = T0.w;
    vec3 uCamRight = T1.xyz;
    vec3 uCamUp = T2.xyz;
    vec3 uCamForward = T3.xyz;
    vec3 uOrigin = T4.xyz;
    vec3 uRight = T5.xyz;
    vec3 uUp = T6.xyz;
    vec3 uAxis = T7.xyz;

    vec3 scaled = aPos * uScale;
    vec3 world = uOrigin + uRight * scaled.x + uUp * scaled.y + uAxis * scaled.z;
    vec3 rel = world - uCamPos;
    float depth = dot(rel, uCamForward);
    vNormal = normalize(uRight * aNormal.x + uUp * aNormal.y + uAxis * aNormal.z);
    vSmooth = normalize(uRight * aSmooth.x + uUp * aSmooth.y + uAxis * aSmooth.z);
    vModel = aPos;
    vKind = aKind;
    vUv = aUv;
    vLocal = scaled;
    vWorld = world;
    if (depth <= 0.02) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        return;
    }
    vec3 cam = vec3(dot(rel, uCamRight), dot(rel, uCamUp), -depth);
    gl_Position = uProj * vec4(cam, 1.0);
}
