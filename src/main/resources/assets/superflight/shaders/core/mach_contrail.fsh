#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uTex;
uniform sampler2D uDepth;

layout(std140) uniform ContrailParams {
    mat4 uProj;
    vec4 P0; // xy=uScreen, z=uBrightness, w=float(uDebug)
    vec4 P1; // x=float(uUseDepth), yzw=0
};

layout(location = 0) in vec2 vUv;
layout(location = 1) in float vAlpha;

layout(location = 0) out vec4 fragColor;

void main() {
    if (int(P0.w + 0.5) == 1) {
        fragColor = vec4(1.0, 0.0, 1.0, 1.0);
        return;
    }
    if (int(P1.x + 0.5) == 1) {
        float scene = texture(uDepth, gl_FragCoord.xy / P0.xy).r;
        if (scene > 0.00001) {
            float zScene = scene;
            #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
            zScene = zScene * 2.0 - 1.0;
            #endif
            float denom = zScene + uProj[2][2];
            if (abs(denom) > 1.0e-7) {
                float dScene = uProj[3][2] / denom;
                float dFrag = 1.0 / max(0.00001, gl_FragCoord.w);
                if (dScene > 0.0 && dFrag > dScene + 0.05) {
                    discard;
                }
            }
        }
    }
    vec4 cloud = texture(uTex, vUv);
    fragColor = vec4(cloud.rgb * P0.z, cloud.a * vAlpha);
}
