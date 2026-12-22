#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uDepthTex;

layout(std140) uniform ChargeOrbParams {
    vec4 CamPosCount;   // xyz = uCamPos, w = float(uCount)
    vec4 CamRightTan;   // xyz = uCamRight, w = uTanHalfFov
    vec4 CamUpAspect;   // xyz = uCamUp, w = uAspect
    vec4 CamForwardUse; // xyz = uCamForward, w = float(uUseDepth)
    vec4 ScreenProj;    // xy = uScreen, z = uProj22, w = uProj32
    vec4 Orbs[24];      // xyz = centre, w = radius
    vec4 Alphas[6];     // 24 floats packed 4 per vec4
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float sceneViewDepth() {
    if (CamForwardUse.w < 0.5) return 1.0e30;
    float sampleD = texture(uDepthTex, gl_FragCoord.xy / ScreenProj.xy).r;
    if (sampleD <= 0.00001) return 1.0e30;
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    sampleD = (sampleD - 0.5) * 2.0;
    #endif
    float denom = sampleD + ScreenProj.z;
    if (abs(denom) < 1.0e-7) return 1.0e30;
    float d = ScreenProj.w / denom;
    return d > 0.0 ? d : 1.0e30;
}

float orbAlpha(int i) {
    vec4 v = Alphas[i >> 2];
    int m = i & 3;
    if (m == 0) return v.x;
    if (m == 1) return v.y;
    if (m == 2) return v.z;
    return v.w;
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 rayDir = normalize(CamForwardUse.xyz
            + CamRightTan.xyz * (ndc.x * CamRightTan.w * CamUpAspect.w)
            + CamUpAspect.xyz * (ndc.y * CamRightTan.w));

    int count = int(CamPosCount.w + 0.5);
    vec3 camPos = CamPosCount.xyz;
    float scene = sceneViewDepth();
    vec3 accum = vec3(0.0);

    for (int i = 0; i < 24; i++) {
        if (i >= count) break;

        vec3 centre = Orbs[i].xyz;
        float radius = Orbs[i].w;
        if (radius <= 0.001) continue;

        vec3 oc = camPos - centre;
        float b = dot(oc, rayDir);
        float c = dot(oc, oc) - radius * radius;
        float disc = b * b - c;
        if (disc < 0.0) continue;

        float sq = sqrt(disc);
        float t = -b - sq;
        if (t < 0.0) t = -b + sq;
        if (t < 0.0) continue;

        if (scene < 1.0e29) {
            float viewDepth = t * max(dot(rayDir, CamForwardUse.xyz), 1.0e-3);
            if (viewDepth > scene + 0.30 + 0.0020 * scene) continue;
        }

        vec3 hit = camPos + rayDir * t;
        vec3 normal = normalize(hit - centre);
        float fresnel = 1.0 - abs(dot(normal, rayDir));
        float rim = pow(fresnel, 0.80);

        float intensity = orbAlpha(i) * (0.10 + 0.90 * rim);
        if (intensity <= 0.002) continue;

        vec3 colour = mix(vec3(0.14, 0.40, 1.0), vec3(0.86, 0.95, 1.0), rim);
        accum += colour * intensity;
    }

    fragColor = vec4(accum, 1.0);
}
