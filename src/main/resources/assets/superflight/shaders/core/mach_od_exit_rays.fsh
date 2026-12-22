#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uDepthTex;

layout(std140) uniform OdExitRaysParams {
    mat4 uProj;
    vec4 CamPosBright;    // xyz = uCamPos, w = uBright
    vec4 CamRightUse;     // xyz = uCamRight, w = float(uUseDepth)
    vec4 CamUpScreenX;    // xyz = uCamUp, w = uScreen.x
    vec4 CamFwdScreenY;   // xyz = uCamForward, w = uScreen.y
};

layout(location = 0) in float vU;
layout(location = 1) in float vSide;
layout(location = 0) out vec4 fragColor;

void main() {
    if (CamRightUse.w > 0.5) {
        vec2 scr = vec2(CamUpScreenX.w, CamFwdScreenY.w);
        float scene = texture(uDepthTex, gl_FragCoord.xy / scr).r;
        // Reverse-Z: closer has GREATER depth; discard if behind scene surface.
        if (scene > 0.00001 && gl_FragCoord.z < scene - 0.00002) {
            discard;
        }
    }
    float t = abs(vSide);
    float soft = exp(-t * t * 3.2) * pow(max(1.0 - t * t, 0.0), 1.2);
    float along = smoothstep(0.0, 0.05, vU) * (1.0 - smoothstep(0.55, 1.0, vU));
    vec3 col = mix(vec3(1.0, 0.96, 0.86), vec3(1.0, 0.52, 0.18), clamp(vU, 0.0, 1.0));
    float a = soft * along * CamPosBright.w;
    if (a < 0.002) {
        discard;
    }
    fragColor = vec4(col * a, 1.0);
}
