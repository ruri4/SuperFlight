#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aDir;
layout(location = 2) in vec3 aUWSide; // x = aU, y = aW, z = aSide

layout(std140) uniform OdExitRaysParams {
    mat4 uProj;
    vec4 CamPosBright;    // xyz = uCamPos, w = uBright
    vec4 CamRightUse;     // xyz = uCamRight, w = float(uUseDepth)
    vec4 CamUpScreenX;    // xyz = uCamUp, w = uScreen.x
    vec4 CamFwdScreenY;   // xyz = uCamForward, w = uScreen.y
};

layout(location = 0) out float vU;
layout(location = 1) out float vSide;

void main() {
    vec3 camPos = CamPosBright.xyz;
    vec3 toCam = normalize(camPos - aPos);
    vec3 side = cross(normalize(aDir + vec3(1.0e-6)), toCam);
    float sl = length(side);
    side = sl < 1.0e-5 ? vec3(0.0, 1.0, 0.0) : side / sl;
    vec3 pos = aPos + side * (aUWSide.z * aUWSide.y * 0.5);
    vec3 rel = pos - camPos;
    float depth = dot(rel, CamFwdScreenY.xyz);
    vU = aUWSide.x;
    vSide = aUWSide.z;
    if (depth <= 0.05) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        return;
    }
    vec3 cam = vec3(dot(rel, CamRightUse.xyz), dot(rel, CamUpScreenX.xyz), -depth);
    gl_Position = uProj * vec4(cam, 1.0);
}
