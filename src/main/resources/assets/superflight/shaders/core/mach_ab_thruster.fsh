#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uTex;
uniform sampler2D uDepthTex;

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

#define uCamPos T0.xyz
#define uScale T0.w
#define uMach T1.w
#define uReveal T2.w
#define uTime T3.w
#define uOrigin T4.xyz
#define uLight T4.w
#define uUseTex int(T5.w + 0.5)
#define uUseDepth int(T6.w + 0.5)
#define uAxis T7.xyz
#define uWire int(T7.w + 0.5)
#define uLightDir T8.xyz
#define uSkyDir T9.xyz
#define uTint T10.xyz
#define uScreen T11.xy
#define uBodyA T12.xyz
#define uBodyB T13.xyz
#define uLegA T14.xyz
#define uLegB T15.xyz

layout(location = 0) in vec3 vNormal;
layout(location = 1) in vec3 vSmooth;
layout(location = 2) in vec3 vModel;
layout(location = 3) in vec2 vUv;
layout(location = 4) in float vKind;
layout(location = 5) in vec3 vLocal;
layout(location = 6) in vec3 vWorld;

layout(location = 0) out vec4 fragColor;

float hash31(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

// Closest distance between two segments: used to cut the shell where the pilot's body is in front
// of it, without asking the depth buffer (which is not reliable under a shader pack here).
float segSegDistance(vec3 p1, vec3 q1, vec3 p2, vec3 q2) {
    vec3 d1 = q1 - p1;
    vec3 d2 = q2 - p2;
    vec3 r = p1 - p2;
    float a = dot(d1, d1);
    float e = dot(d2, d2);
    float f = dot(d2, r);
    float s;
    float t;
    if (a <= 1.0e-6 && e <= 1.0e-6) {
        return length(p1 - p2);
    } else if (a <= 1.0e-6) {
        s = 0.0;
        t = clamp(f / e, 0.0, 1.0);
    } else {
        float c = dot(d1, r);
        if (e <= 1.0e-6) {
            t = 0.0;
            s = clamp(-c / a, 0.0, 1.0);
        } else {
            float b = dot(d1, d2);
            float denom = a * e - b * b;
            s = denom != 0.0 ? clamp((b * f - c * e) / denom, 0.0, 1.0) : 0.0;
            t = (b * s + f) / e;
            if (t < 0.0) {
                t = 0.0;
                s = clamp(-c / a, 0.0, 1.0);
            } else if (t > 1.0) {
                t = 1.0;
                s = clamp((b - c) / a, 0.0, 1.0);
            }
        }
    }
    return length((p1 + d1 * s) - (p2 + d2 * t));
}

float vnoise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * (3.0 - 2.0 * f);
    float n000 = hash31(i);
    float n100 = hash31(i + vec3(1.0, 0.0, 0.0));
    float n010 = hash31(i + vec3(0.0, 1.0, 0.0));
    float n110 = hash31(i + vec3(1.0, 1.0, 0.0));
    float n001 = hash31(i + vec3(0.0, 0.0, 1.0));
    float n101 = hash31(i + vec3(1.0, 0.0, 1.0));
    float n011 = hash31(i + vec3(0.0, 1.0, 1.0));
    float n111 = hash31(i + vec3(1.0, 1.0, 1.0));
    return mix(mix(mix(n000, n100, u.x), mix(n010, n110, u.x), u.y),
               mix(mix(n001, n101, u.x), mix(n011, n111, u.x), u.y), u.z);
}

void main() {
    // Back face: the per-face normal is authored outward, so this test is independent of the
    // frame handedness (which flips between the model-space and world-space flight branches and
    // made a fixed GL culling side show the inside of the shell).
    if (uWire == 0 && dot(normalize(vNormal), normalize(uCamPos - vWorld)) < 0.0) {
        discard;
    }
    // Occlusion against the real scene depth: whatever the level already rendered at this
    // pixel (the pilot's model, terrain, walls) hides the shell exactly, instead of the body
    // capsules that never lined up with the animated pose. The depth copy is requested once
    // per frame in the draw pass; when it is not readable (a shader pack replaced the depth
    // attachment) the capsules stay as the fallback.
    if (uUseDepth == 1) {
        float pilot = texture(uDepthTex, gl_FragCoord.xy / uScreen).r;
        if (pilot > 0.00001) {
            float zPilot = pilot;
            float zFrag = gl_FragCoord.z;
            #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
            zPilot = zPilot * 2.0 - 1.0;
            zFrag = zFrag * 2.0 - 1.0;
            #endif
            float denomP = zPilot + uProj[2][2];
            float denomF = zFrag + uProj[2][2];
            if (abs(denomP) > 1.0e-7 && abs(denomF) > 1.0e-7) {
                float dPilot = uProj[3][2] / denomP;
                float dFrag = uProj[3][2] / denomF;
                if (dPilot > 0.0 && dFrag > dPilot + 0.02) {
                    discard;
                }
            }
        }
    }
    // Colour comes from the Blockbench atlas: the panel lines, engine bands, intake fan and
    // nozzle rings are painted into it. Keeping only four name-based flat colours (what the
    // first version did) is exactly why the model looked detailed in Blockbench and lost all of
    // it in game.
    vec4 texel = uUseTex == 1 ? texture(uTex, vUv) : vec4(0.0);
    vec3 base = uUseTex == 1 ? texel.rgb : vec3(0.87, 0.90, 0.93);
    float emissive = vKind > 2.5 ? 1.0 : 0.0;
    if (uUseTex == 0) {
        if (vKind > 2.5) {
            base = vec3(0.31, 0.85, 1.0);
        } else if (vKind > 1.5) {
            base = vec3(0.37, 0.45, 0.59);
        } else if (vKind > 0.5) {
            base = vec3(0.97, 0.98, 1.00);
        }
    }

    if (uWire == 1) {
        float front = clamp(-vLocal.z * 0.32 + 0.55, 0.0, 1.0);
        float lit = smoothstep(front - 0.28, front + 0.06, uReveal * 1.3);
        float pulse = 0.75 + 0.25 * sin(uTime * 9.0 + vLocal.z * 4.0);
        vec3 wire = mix(vec3(0.35, 0.75, 1.0), vec3(0.85, 1.0, 1.0), emissive);
        float fade = 1.0 - smoothstep(0.55, 1.0, uReveal);
        fragColor = vec4(wire * lit * pulse * fade * (1.2 + 1.6 * uReveal), 1.0);
        return;
    }

    float n = vnoise3(vLocal * 11.0 + 7.3);
    float th = mix(1.15, -0.15, uReveal);
    float a = smoothstep(th, th + 0.22, n);
    if (a <= 0.01) {
        discard;
    }
    vec3 nn = normalize(vNormal);
    // The direction uniforms stay untouched when a lookup fails, so normalise defensively: a
    // zero vector would give NaN and paint the whole pack black.
    vec3 lightVector = uLightDir;
    vec3 skyVector = uSkyDir;
    float lightLength = length(lightVector);
    float skyLength = length(skyVector);
    float lam = lightLength > 1.0e-4 ? max(dot(nn, lightVector / lightLength), 0.0) : 0.35;
    float dome = skyLength > 1.0e-4 ? max(dot(nn, skyVector / skyLength), 0.0) : 0.5;
    float rim = pow(1.0 - lam, 2.5);
    // World light: the shell is real geometry, so the diffuse half follows the pilot's light
    // level (night, caves, torchlight) while the glow lip keeps its own emission. The key
    // light follows the actual sun so turning and rolling move the lit side; the floor stays
    // high enough that a shadow side is still a readable grey rather than a black silhouette
    // (the first version of this term kept only the sun and every away-facing plate went
    // black).
    float lightLevel = clamp(uLight, 0.0, 1.0);
    float ambient = mix(0.20, 1.0, lightLevel);
    // Scene hue: the shader pack's colour temperature (sunset orange, nether red, underwater blue)
    // is copied from the frame centre (SceneTint) and multiplied into the diffuse term; the
    // luminance was normalised away there, so the light level still sets the brightness.
    vec3 tint = length(uTint) > 1.0e-4 ? uTint : vec3(1.0);
    vec3 diffuse = base * (0.46 + 0.20 * dome + 0.50 * lam) * ambient * tint;
    // Metal highlight: without a specular term the plates read as flat paint. The sun direction is
    // the same one the diffuse uses, so the highlight moves with the sun and the roll.
    vec3 viewDir = normalize(uCamPos - vWorld);
    vec3 lightDir = lightLength > 1.0e-4 ? lightVector / lightLength : nn;
    vec3 halfDir = normalize(lightDir + viewDir);
    float specular = pow(max(dot(nn, halfDir), 0.0), 26.0) * 0.32 * (0.35 + 0.65 * lam)
            * (0.35 + 0.65 * lightLevel);
    vec3 col = diffuse
            + vec3(0.78, 0.86, 1.0) * specular * tint
            + vec3(0.30, 0.55, 0.75) * rim * 0.20 * ambient * tint;
    vec3 glowCol = uUseTex == 1 ? mix(vec3(0.37, 0.91, 1.0), base, 0.55)
                                : vec3(0.37, 0.91, 1.0);
    col += glowCol * emissive * (0.9 + 0.35 * sin(uTime * 11.0 + vLocal.z * 7.0));
    float edge = 1.0 - smoothstep(0.0, 0.30, abs(n - th - 0.10));
    col += vec3(0.45, 0.85, 1.0) * edge * (1.0 - uReveal) * 2.2;
    fragColor = vec4(col * a, a);
}
