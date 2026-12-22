#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uDepthTex;

layout(std140) uniform RemoteFxParams {
    vec4 CamRightTan;        // xyz=uCamRight, w=uTanHalfFov
    vec4 CamUpAspect;        // xyz=uCamUp, w=uAspect
    vec4 CamFwdTime;         // xyz=uCamForward, w=uTime
    vec4 Counts;             // x=uCount, y=uVapCount, z=uStarCount, w=uUseDepth
    vec4 ScreenProj;         // xy=uScreen, z=uProj22, w=uProj32
    vec4 OriginLen[8];       // xyz=uOrigin[i], w=uLen[i]
    vec4 AxisRadius[8];      // xyz=uAxis[i], w=uRadius[i]
    vec4 CenterInt[8];       // xyz=uCenter[i], w=uIntensity[i]
    vec4 Burn[2];            // 8 floats uBurn[0..7]
    vec4 VapPosRad[8];       // xyz=uVapPos[i], w=uVapRadius[i]
    vec4 VapAlpha[2];        // 8 floats uVapAlpha[0..7]
    vec4 StarPosSizeAlpha[8];// xy=uStarPos[i], z=uStarSize[i], w=uStarAlpha[i]
    vec4 StarDepth[2];       // 8 floats uStarDepth[0..7]
};

#define uCamRight CamRightTan.xyz
#define uTanHalfFov CamRightTan.w
#define uCamUp CamUpAspect.xyz
#define uAspect CamUpAspect.w
#define uCamForward CamFwdTime.xyz
#define uTime CamFwdTime.w
#define uCount int(Counts.x + 0.5)
#define uVapCount int(Counts.y + 0.5)
#define uStarCount int(Counts.z + 0.5)
#define uUseDepth int(Counts.w + 0.5)
#define uScreen ScreenProj.xy
#define uProj22 ScreenProj.z
#define uProj32 ScreenProj.w

float pick8(vec4 a[2], int i) {
    vec4 v = a[i >> 2];
    int m = i & 3;
    if (m == 0) return v.x;
    if (m == 1) return v.y;
    if (m == 2) return v.z;
    return v.w;
}
float burnVal(int i) { return pick8(Burn, i); }
float vapAlphaVal(int i) { return pick8(VapAlpha, i); }
float starDepthVal(int i) { return pick8(StarDepth, i); }

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float sceneViewDepth() {
    if (uUseDepth == 0) return 1.0e30;
    float sampleD = texture(uDepthTex, gl_FragCoord.xy / uScreen).r;
    if (sampleD <= 0.00001) return 1.0e30;
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    sampleD = (sampleD - 0.5) * 2.0;
    #endif
    float denom = sampleD + uProj22;
    if (abs(denom) < 1.0e-7) return 1.0e30;
    float d = uProj32 / denom;
    return d > 0.0 ? d : 1.0e30;
}

// True when a surface the observer already sees is closer than this point of the effect along the view
// axis: the terrain / blocks / remote body hides it.
bool hiddenBehindScene(float rayDistance, vec3 rd) {
    float scene = sceneViewDepth();
    if (scene >= 1.0e29) return false;
    float viewDepth = rayDistance * max(dot(rd, uCamForward), 1.0e-3);
    return viewDepth > scene + 0.30 + 0.0020 * scene;
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 rd = normalize(uCamForward
            + uCamRight * (ndc.x * uTanHalfFov * uAspect)
            + uCamUp * (ndc.y * uTanHalfFov));

    vec3 accum = vec3(0.0);

    for (int i = 0; i < 8; i++) {
        if (i >= uCount) break;
        float len = max(OriginLen[i].w, 0.5);
        float rad = max(AxisRadius[i].w, 0.05);
        vec3 o = OriginLen[i].xyz;
        vec3 a = AxisRadius[i].xyz;

        // Closest point of the exhaust segment to this pixel ray. The segment starts at the nozzle and
        // runs backwards along the aircraft; the flame profile expands and fades towards the tip.
        float dOD = dot(o, rd);
        float dOA = dot(o, a);
        float bb = dot(rd, a);
        float ee = 1.0 - bb * bb;
        float s = ee > 1.0e-4 ? (dOD * bb - dOA) / ee : 0.0;
        s = clamp(s, 0.0, len);
        float t = dOD + s * bb;
        if (t > 0.05 && !hiddenBehindScene(t, rd)) {
            float x = s / len;
            vec3 hit = rd * t;
            vec3 axisPoint = o + a * s;
            float d = length(hit - axisPoint);
            float r = rad * (0.85 + 2.1 * x) * (1.0 - 0.30 * x * x);
            // Lower bound grows with the distance so a 2 km aircraft still keeps a pixel or two.
            float rp = max(r, t * 0.0016);
            float core = exp(-(d * d) / (rp * rp) * 2.4);
            float env = pow(1.0 - x, 1.35);
            // Shock diamonds: soft bands drifting backwards along the flame.
            env *= 0.80 + 0.20 * sin(x * 22.0 - uTime * 14.0);
            vec3 cold = vec3(0.40, 0.66, 1.0);
            vec3 hot = vec3(1.0, 0.97, 0.92);
            vec3 col = mix(hot, cold, pow(x, 0.55));
            col = mix(col, vec3(1.0, 0.48, 0.14), burnVal(i) * 0.75);
            accum += col * core * env * CenterInt[i].w;
        }

        // OVERDRIVE: the aircraft itself is a white-hot fireball (the pilot's screen is owned by the
        // meteor, from the outside it reads as a burning flash with an orange rim).
        if (burnVal(i) > 0.01) {
            vec3 c = CenterInt[i].xyz;
            float tc = max(dot(c, rd), 0.0);
            if (tc > 0.0 && !hiddenBehindScene(tc, rd)) {
            float d = length(rd * tc - c);
            float rr = max(2.4, tc * 0.0028);
            float glow = exp(-(d * d) / (rr * rr) * 2.2)
                    + 0.55 * exp(-(d * d) / (rr * rr * 9.0) * 2.2);
            float flicker = 0.85 + 0.15 * sin(uTime * 37.0 + float(i) * 1.7);
            accum += vec3(1.0, 0.94, 0.84) * glow * burnVal(i) * CenterInt[i].w * 1.6 * flicker;
            accum += vec3(1.0, 0.55, 0.22) * glow * 0.35 * burnVal(i);
            }
        }
    }

    // Transient condensation / sonic boom puffs: soft expanding white spheres.
    for (int i = 0; i < 8; i++) {
        if (i >= uVapCount) break;
        vec3 c = VapPosRad[i].xyz;
        float tc = max(dot(c, rd), 0.0);
        if (tc <= 0.0 || hiddenBehindScene(tc, rd)) continue;
        float d = length(rd * tc - c);
        float rr = max(VapPosRad[i].w, tc * 0.0022);
        float glow = exp(-(d * d) / (rr * rr) * 1.8);
        accum += vec3(0.82, 0.90, 1.0) * glow * vapAlphaVal(i);
    }

    // Charge cross stars: the same cross the pilot sees while the OVERDRIVE charges, projected at
    // that player's charge anchor. Strength follows the charge progress; the size follows the same
    // 5x bounded distance growth as the meteor.
    for (int i = 0; i < 8; i++) {
        if (i >= uStarCount) break;
        // Charge cross star: hidden when the charge anchor is behind a surface the observer sees.
        float scene = sceneViewDepth();
        if (scene < 1.0e29 && starDepthVal(i) > scene + 0.35 + 0.0020 * scene) continue;
        vec2 d = (texCoord - StarPosSizeAlpha[i].xy) * vec2(uAspect, 1.0) * StarPosSizeAlpha[i].z;
        float ax = exp(-abs(d.x) * 210.0) * exp(-abs(d.y) * 3.0);
        float ay = exp(-abs(d.y) * 210.0) * exp(-abs(d.x) * 3.0);
        float core = exp(-dot(d, d) * 2000.0);
        accum += vec3(0.74, 0.88, 1.0) * (core * 2.6 + ax + ay) * StarPosSizeAlpha[i].w;
    }

    fragColor = vec4(accum, 1.0);
}
