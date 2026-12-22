#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uDepthTex;

layout(std140) uniform AbPlumeParams {
    mat4 uProj;
    vec4 C0;  // xyz=uCamPos, w=uTanHalfFov
    vec4 C1;  // xyz=uCamRight, w=uAspect
    vec4 C2;  // xyz=uCamUp, w=uScreenH
    vec4 C3;  // xyz=uCamForward, w=float(uSteps)
    vec4 C4;  // xy=uScreen, z=float(uUseDepth), w=uPlumeShake
    vec4 C5;  // xyz=uBodyA, w=uLength
    vec4 C6;  // xyz=uBodyB, w=uRadiusMax
    vec4 C7;  // xyz=uLegA, w=uEmerge
    vec4 C8;  // xyz=uLegB, w=uIntensity
    vec4 C9;  // xyz=uOrigin, w=uTime
    vec4 C10; // xyz=uAxis, w=0
    vec4 C11; // xyz=uRight, w=0
    vec4 C12; // xyz=uUp, w=0
    vec4 uP0;
    vec4 uP1;
    vec4 uP2;
    vec4 uP3;
    vec4 uP4;
    vec4 uP5;
    vec4 uP6;
    vec4 uP7;
    vec4 uP8;
    vec4 uP9;
    vec4 uP10;
    vec4 uP11;
    vec4 uP12;
    vec4 uP13;
    vec4 uP14;
    vec4 uP15;
    vec4 uP16;
    vec4 uP17;
    vec4 uP18;
    vec4 uP19;
    vec4 uP20;
    vec4 uP21;
    vec4 uP22;
    vec4 uP23;
    vec4 uP24;
    vec4 Col0; // xyz=uCoreColor
    vec4 Col1; // xyz=uEdgeColor
    vec4 Col2; // xyz=uFlowColor
    vec4 Col3; // xyz=uRingColor
    vec4 Col4; // xyz=uRingCoreColor
    vec4 Col5; // xyz=uWakeColor
    vec4 Col6; // xyz=uAirColor
    vec4 Col7; // xyz=uMagColor
};

#define uCamPos C0.xyz
#define uTanHalfFov C0.w
#define uCamRight C1.xyz
#define uAspect C1.w
#define uCamUp C2.xyz
#define uScreenH C2.w
#define uCamForward C3.xyz
#define uSteps int(C3.w + 0.5)
#define uScreen C4.xy
#define uUseDepth int(C4.z + 0.5)
#define uPlumeShake C4.w
#define uBodyA C5.xyz
#define uLength C5.w
#define uBodyB C6.xyz
#define uRadiusMax C6.w
#define uLegA C7.xyz
#define uEmerge C7.w
#define uLegB C8.xyz
#define uIntensity C8.w
#define uOrigin C9.xyz
#define uTime C9.w
#define uAxis C10.xyz
#define uRight C11.xyz
#define uUp C12.xyz
#define uCoreColor Col0.xyz
#define uEdgeColor Col1.xyz
#define uFlowColor Col2.xyz
#define uRingColor Col3.xyz
#define uRingCoreColor Col4.xyz
#define uWakeColor Col5.xyz
#define uAirColor Col6.xyz
#define uMagColor Col7.xyz

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float hash31(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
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

float fbm2(vec3 p) {
    return vnoise3(p) * 0.65 + vnoise3(p * 2.07 + vec3(3.7, 1.1, 8.2)) * 0.35;
}

// Closest distance between two segments, so a flame sample can be tested against the pilot's
// body without needing a scene depth buffer (which some shader packs do not leave readable).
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

// Squared anisotropic distance (in half-width units) between the view ray and a thin
// circle of radius R around the plume axis at axial position si. Sampling such a thin
// ring inside the ray march gives salt-and-pepper dots (a 40 step march mostly misses
// it), so rings / wake collars are shaded from this exact distance instead.
float ringCoverage(float si, float R, float halfR, float halfA,
                   vec3 camPos, vec3 rd, vec3 origin, vec3 axis,
                   float md, float nd, float t0, float t1, out float grazing, out float hitAng) {
    float best = 1.0e9;
    vec3 bestPerp = vec3(1.0, 0.0, 0.0);
    // candidate 1: where the ray crosses the ring's plane
    if (abs(nd) > 1.0e-4) {
        vec3 q = camPos + rd * clamp((si - md) / nd, t0, t1) - origin;
        float sq = dot(q, axis);
        vec3 perp = q - axis * sq;
        float dR = (length(perp) - R) / halfR;
        float dA = (sq - si) / halfA;
        best = dR * dR + dA * dA;
        bestPerp = perp;
    }
    // candidate 2: closest approach of the ray to the axis (rings seen edge-on)
    {
        vec3 q0 = camPos - origin;
        vec3 q0p = q0 - axis * dot(q0, axis);
        vec3 rdp = rd - axis * dot(rd, axis);
        vec3 q = camPos + rd * clamp(-dot(q0p, rdp) / max(dot(rdp, rdp), 1.0e-6), t0, t1) - origin;
        float sq = dot(q, axis);
        vec3 perp = q - axis * sq;
        float dR = (length(perp) - R) / halfR;
        float dA = (sq - si) / halfA;
        float d2 = dR * dR + dA * dA;
        if (d2 < best) {
            best = d2;
            bestPerp = perp;
        }
    }
    // How fast the distance changes across the screen: where the view ray runs along the
    // ring tangent (grazing), a plain distance-to-curve field stretches the ring into a
    // wide bright band, so thickness knobs only moved those bands. Reporting the tangent
    // component perpendicular to the ray lets the caller normalise that away.
    vec3 perpN = length(bestPerp) > 1.0e-5 ? normalize(bestPerp) : vec3(1.0, 0.0, 0.0);
    vec3 tangent = normalize(cross(axis, perpN));
    float tr = dot(tangent, rd);
    grazing = sqrt(max(0.0, 1.0 - tr * tr));
    hitAng = atan(dot(perpN, uUp), dot(perpN, uRight));
    return best;
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 rd = normalize(uCamForward
            + uCamRight * (ndc.x * uTanHalfFov * uAspect)
            + uCamUp * (ndc.y * uTanHalfFov));

    vec3 origin = uOrigin;
    // whole plume shivers with the throttle (rings / shell / streaks all move together)
    origin += vec3(sin(uTime * 131.0) + 0.5 * sin(uTime * 257.0 + 1.3),
                   cos(uTime * 149.0 + 0.7) + 0.5 * sin(uTime * 271.0 + 2.1),
                   sin(uTime * 167.0 + 1.9) + 0.5 * cos(uTime * 233.0 + 0.4))
            * uPlumeShake;
    vec3 axis = normalize(uAxis);
    vec3 m = uCamPos - origin;
    float nd = dot(rd, axis);
    float md = dot(m, axis);
    float a = max(1.0 - nd * nd, 1.0e-5);
    float b = 2.0 * (dot(m, rd) - md * nd);
    float c = dot(m, m) - md * md - uRadiusMax * uRadiusMax;
    float disc = b * b - 4.0 * a * c;
    if (disc < 0.0) {
        discard;
    }
    float sq = sqrt(disc);
    float t0 = (-b - sq) / (2.0 * a);
    float t1 = (-b + sq) / (2.0 * a);
    if (abs(nd) > 1.0e-4) {
        float ta = -md / nd;
        float tb = (uLength - md) / nd;
        t0 = max(t0, min(ta, tb));
        t1 = min(t1, max(ta, tb));
    }
    t0 = max(t0, 0.02);
    if (t1 <= t0) {
        discard;
    }

    // Distance to whatever the level already drew at this pixel: one texture fetch per pixel
    // gives exact occlusion by the pilot's model and the terrain (the old body capsules never
    // followed the animated pose, so the flame painted straight over the model). Samples past
    // this distance are behind that surface and are skipped.
    float tLimit = 1.0e9;
    if (uUseDepth == 1) {
        float scene = texture(uDepthTex, gl_FragCoord.xy / uScreen).r;
        if (scene > 0.00001) {
            float zNdc = scene;
            #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
            zNdc = zNdc * 2.0 - 1.0;
            #endif
            float denom = zNdc + uProj[2][2];
            if (abs(denom) > 1.0e-7) {
                float d = uProj[3][2] / denom;
                if (d > 0.0) {
                    float cosA = max(dot(rd, normalize(uCamForward)), 0.05);
                    tLimit = d / cosA;
                    if (t0 > tLimit) {
                        discard;
                    }
                }
            }
        }
    }

    float mouth = max(0.02, uP0.x);
    float tipR = max(0.01, uP0.y);
    float expo = max(0.05, uP0.z);
    float tubeOpacity = uP1.x;
    float tubeFade = max(0.01, uP1.y);
    float coreBright = uP1.z;
    float coreClear = clamp(uP1.w, 0.0, 1.0);
    float hollowStart = uP2.x;
    float hollowSpan = max(0.03, uP2.y);
    float edgeBright = uP2.z;
    float edgeDecay = max(0.01, uP2.w);
    float outBright = uP3.x;
    float outWidth = max(0.02, uP3.y);
    float outFalloff = max(0.05, uP3.z);
    float inBright = uP3.w;
    float inWidth = max(0.02, uP4.x);
    float inFalloff = max(0.05, uP4.y);
    float edgeTail = clamp(uP4.z, 0.0, 1.0);
    float tubeGlow = uP4.w;
    float flowBright = uP5.x;
    float flowSpeed = uP5.y;
    float flowSpread = clamp(uP5.z, 0.0, 1.0);
    float flowDecay = max(0.0, uP5.w);
    float streakContrast = uP6.x;
    float streakLen = max(0.05, uP6.y);
    float streakWidth = max(0.05, uP6.z);
    float flowTail = clamp(uP6.w, 0.0, 1.0);
    float edgeNoise = max(0.0, uP7.x);
    float edgeNoiseFreq = max(0.0, uP7.y);
    float globalOpacity = max(0.0, uP7.z);
    float cellCount = uP8.x;
    float cellStart = uP8.y;
    float cellSpacing = max(0.01, uP8.z);
    float cellDia = uP8.w;
    float ringBright = uP9.x;
    float ringWidth = max(0.004, uP9.y);
    float ringDecay = uP9.z;
    float ringTail = clamp(uP9.w, 0.0, 1.0);
    float ringNoise = uP10.x;
    float ringNoiseFreq = uP10.y;
    float wakeBright = uP10.z;
    float wakeDecay = uP10.w;
    float wakeLen = uP11.x;
    float wakeWidth = max(0.02, uP11.y);
    float wakeDia = uP11.z;
    float wakeTail = clamp(uP11.w, 0.0, 1.0);
    float wakeNoise = uP12.x;
    float wakeNoiseFreq = uP12.y;
    float nozzleDisc = uP12.z;
    float nozzleSize = uP12.w;
    float shellW = max(0.02, uP14.x);
    float ringAxScale = max(0.2, uP14.y);
    float ringRadScale = max(0.02, uP14.z);
    float wakeAxScale = max(0.1, uP14.w);
    float exposure = max(0.01, uP15.x);
    float masterOn = uP15.y;
    float bodyOn = uP15.z;
    float edgeOn = uP15.w;
    float flowOn = uP16.x;
    float ringOn = uP16.y;
    float wakeOn = uP16.z;
    float nozzleOn = uP16.w;
    float magentaAmt = uP13.x;
    float magentaRadius = uP13.y;
    float flowDia = max(0.05, uP13.z);
                    float haloWidth = max(0.02, uP17.x);
    float magentaWidth = max(0.01, uP17.y);
    float ringCoreW = clamp(uP17.z, 0.1, 2.0);
    float coreRadius = max(0.05, uP17.w);
    float discSoft = max(0.2, uP18.x);
    float ringShake = max(0.0, uP18.y);      // fast wobble amplitude, blocks
    float ringShakeFreq = max(0.0, uP18.z);  // wobble speed, Hz-ish
    float ringFlicker = clamp(uP18.w, 0.0, 1.0);
    float emergeSpeed = max(0.0, uP19.x);   // how fast the body boils/shimmers
    float edgeSpeed = max(0.0, uP19.y);     // edge noise drift speed
    float rimRadius = clamp(uP20.x, 0.05, 3.0);
    float rimThick = max(0.01, uP20.y);
    float rimNoiseFreq = max(0.0, uP20.z);
    float rimSpeed = uP20.w;
    float rimNoise = clamp(uP19.z, 0.0, 4.0);
    float emergeCarve = clamp(uP21.x, 0.0, 1.0);
    float midClear = clamp(uP21.y, 0.0, 1.0);
    float airBright = max(0.0, uP22.x);
    float airDia = max(0.005, uP22.y);
    float airThick = max(0.002, uP22.z);
    float airLen = max(0.015, uP22.w);
    float airNoise = max(0.0, uP23.x);
    float airNoiseFreq = max(0.0, uP23.y);
    float airSpeed = uP23.z;
    float airDecay = max(0.0, uP23.w);
    float airTail = clamp(uP24.x, 0.0, 1.0);
    float airOn = uP24.y;
    float airOffset = uP24.z;
    float airFadeIn = clamp(uP24.w, 0.0, 1.0);
    float flowOffset = uP0.w;
    float wakeOffset = uP7.w;
    float ringOffset = uP13.w;

    // How far out from the tube axis any radial feature can reach, in tube radii.
    // Rings / wake collars / streak lanes are allowed to sit well outside the tube wall,
    // so this must follow their own diameters instead of the old "1 + outWidth" cap
    // (that cap is why the diameter sliders used to stop doing anything past ~1.25).
    float rnLimit = 1.0 + max(outWidth, 0.05);
    rnLimit = max(rnLimit, cellDia + 3.0 * ringRadScale);
    rnLimit = max(rnLimit, wakeDia * (1.0 + 3.0 * wakeWidth));
    rnLimit = max(rnLimit, flowDia);
    rnLimit = max(rnLimit, 1.0 + 2.2 * haloWidth);
    // the nozzle disc / magenta holder are sized in absolute units, convert to tube radii
    rnLimit = max(rnLimit, max(0.30 * nozzleSize,
            (magentaRadius + 2.5 * magentaWidth) * nozzleSize / 6.0));

    int STEPS = clamp(uSteps, 8, 160);
    float dt = (t1 - t0) / float(STEPS);
    float jitter = fract(sin(dot(texCoord, vec2(12.9898, 78.233)) + uTime) * 43758.5453);
    vec3 acc = vec3(0.0);
    float seconds = uTime;

    // The pilot's body, as two capsules passed in from the CPU and anchored on the effect frame
    // origin: torso from the hips to the shoulders, legs from the feet to the knees. A flame
    // sample whose view ray runs through either one is behind the body and must not be added.
    vec3 torsoTop = uBodyB;
    vec3 torsoBottom = uBodyA;
    vec3 legsTop = uLegB;
    vec3 legsBottom = uLegA;

    for (int i = 0; i < STEPS; i++) {
        float tRay = t0 + (float(i) + jitter) * dt;
        vec3 p = uCamPos + rd * tRay;
        if (tRay > tLimit) {
            break;      // everything past the scene surface is hidden
        }
        vec3 rel = p - origin;
        float s = dot(rel, axis);
        if (s < 0.0 || s > uLength) {
            continue;
        }
        float tt = s / uLength;
        vec3 perp = rel - axis * s;
        float radial = length(perp);
        float ang = atan(dot(perp, uUp), dot(perp, uRight));

        float baseR = mix(mouth, tipR, pow(tt, expo));
        float rt = max(0.02, baseR);
        float rn = radial / rt;
        if (rn > rnLimit) {
            continue;
        }

        float tailE = edgeTail <= 0.001 ? 1.0 : 1.0 - smoothstep(1.0 - edgeTail, 1.0, tt);
        float tailF = flowTail <= 0.001 ? 1.0 : 1.0 - smoothstep(1.0 - flowTail, 1.0, tt);
        float tailR = ringTail <= 0.001 ? 1.0 : 1.0 - smoothstep(1.0 - ringTail, 1.0, tt);
        float tailW = wakeTail <= 0.001 ? 1.0 : 1.0 - smoothstep(1.0 - wakeTail, 1.0, tt);
        float fade = max(0.0, 1.0 - tt);

        // ---- edge layer: a hollow shell wrapped around the tube ----
        // One thin radial gaussian at rimRadius.  Because it is a shell, the ray only
        // travels along the wall where it grazes the silhouette, so the rim is always the
        // brightest part and the middle stays see-through, from every viewing angle.
        // The width is widened to at least one ray step (in rim-radii) so a thin shell
        // can never break up into raymarch speckle.
        vec3 perpDir = perp / max(radial, 1.0e-4);
        float rimSlope = abs(dot(rd - axis * nd, perpDir));
        float rimSig = max(0.02, rimThick) + dt * rimSlope / max(baseR, 0.02);
        float rimD = (rn - rimRadius) / rimSig;
        float shell = exp(-rimD * rimD);
        // ä¸­é´é: 1 = pure hollow shell, 0 = the inside is filled up as well
        shell += (1.0 - midClear) * (1.0 - smoothstep(0.0, max(rimRadius, 0.05), rn)) * 0.85;
        // noise streaming towards the tail:  rimSpeed is in blocks per second
        float rimN = fbm2(vec3((tt - seconds * rimSpeed / uLength) * rimNoiseFreq, ang * 1.1, 5.3));
        shell *= max(0.0, 1.0 + rimNoise * (rimN * 2.0 - 1.0));
        float rimFade = pow(fade, edgeDecay) * tailE;
        vec3 emission = uEdgeColor * shell * rimFade * edgeBright * 0.5 * edgeOn;

        // see-through bore: solid right behind the circle, empty further out
        float solid = 1.0 - coreClear * smoothstep(hollowStart, hollowStart + hollowSpan, tt);
        float body = tubeOpacity * pow(fade, tubeFade) * solid * coreBright * 0.05
                * (1.0 - smoothstep(coreRadius * 0.8, coreRadius, rn));
        emission += uCoreColor * body * bodyOn * (0.55 + 0.45 * smoothstep(0.2, 1.0, rn));

        // streaking air along the bore (flowDia = streak region diameter, in tube radii;
        // flowSpread now = how soft the lane edge is, 0.55 = the old hard-coded value)
        float sp = flowDia;
        float lane = 1.0 - smoothstep(sp * clamp(flowSpread, 0.05, 0.95), sp, rn);
        // streak texture: flowSpeed is in blocks/second (independent of the stripe length),
        // and streakWidth scales the cross-section feature size (bigger = fatter wisps)
        float stW = clamp(streakWidth, 0.1, 8.0);
        float flowN = fbm2(vec3((tt + flowOffset / uLength) * streakLen * 9.0
                        - seconds * flowSpeed * (streakLen * 9.0 / uLength),
                rn * (2.2 / stW), ang * (1.6 / stW) + seconds * 0.25));
        float streak = smoothstep(0.78 - streakContrast * 0.20, 1.0, flowN * 0.6 + 0.4 * (1.0 - rn / max(sp, 0.1)));
        emission += uFlowColor * streak * lane * flowBright * pow(fade, flowDecay) * tailF * 0.55 * flowOn;

        // ---- Mach-ring airflow: a soft turbulent puff trailing behind every shock
        // diamond (it used to be drawn as hard glowing circles, which read as rings) ----
        if (airOn > 0.5 && cellCount > 0.5 && airBright > 0.001) {
            float cellPosA = (tt - cellStart) / cellSpacing;
            int nearestA = int(floor(cellPosA + 0.5));
            for (int kA = -1; kA <= 1; kA++) {
                int ciA = nearestA + kA;
                if (ciA < 0 || float(ciA) > cellCount - 0.5) {
                    continue;
                }
                float tiA = cellStart + float(ciA) * cellSpacing;
                if (tiA <= 0.0 || tiA >= 0.98) {
                    continue;
                }
                float dsA = s - (tiA * uLength + airOffset);
                if (dsA < 0.0 || dsA > airLen) {
                    continue;
                }
                float rAir = max(0.004, airDia * mix(mouth, tipR, pow(tiA, expo)));
                // only a light anti-speckle widening so tiny settings really get tiny
                float sigA = max(0.002, min(airThick, 0.85) * rAir) + dt * 0.30;
                float dA = (radial - rAir) / sigA;
                // hollow centre so it reads as a ring of air, not a filled blob
                float holeMask = smoothstep(0.0, 0.55 * rAir, radial);
                float axT = dsA / max(0.012, airLen);
                // soft ramp at the ring end so the airflow does not start with a hard edge
                float fadeIn = airFadeIn <= 0.001 ? 1.0 : smoothstep(0.0, airFadeIn, axT);
                float prof = exp(-dA * dA) * holeMask * fadeIn
                        * exp(-pow(dsA / max(0.012, airLen * 0.45), 2.0));
                if (prof > 0.002) {
                    float aN = fbm2(vec3((s - seconds * airSpeed) * airNoiseFreq,
                            ang * 1.2, float(ciA) * 3.1 + 7.0));
                    float dens = max(0.0, 1.0 + airNoise * (aN * 2.0 - 1.0));
                    float tailA = airTail <= 0.001 ? 1.0
                            : 1.0 - smoothstep(1.0 - airTail, 1.0, tiA);
                    float decayA = pow(max(0.0, 1.0 - tiA), airDecay);
                    emission += uAirColor * (prof * dens * tailA * decayA) * airBright * 0.25;
                }
            }
        }

        // nozzle: white hot disc with the magenta flame holder
        float discOn = 1.0 - smoothstep(0.008, 0.048, tt);
        float rootR = max(0.02, mouth * (nozzleSize / 6.0));
        float rootN = radial / rootR;
        emission += vec3(1.0) * nozzleDisc * discOn * exp(-rootN * rootN * discSoft) * 0.85 * nozzleOn;
        emission += uMagColor * magentaAmt * discOn
                * exp(-pow((rootN - magentaRadius) / magentaWidth, 2.0)) * 0.9 * nozzleOn;

        float emergeN = smoothstep(0.78 - 0.60 * uEmerge, 1.16 - 0.60 * uEmerge,
                fbm2(vec3(s * 1.7 - seconds * emergeSpeed, rn * 1.6, ang)));
        // noise carve: 0 = solid, 1 = old carve behavior
        float emerge = mix(1.0, emergeN, emergeCarve);
        acc += emission * (globalOpacity * uIntensity * emerge * dt);
    }


    // ---- Mach rings + wake collars, shaded analytically ----
    // (see ringCoverage: exact ray-to-circle distance, so they stay solid at any angle
    //  and get one-pixel anti-aliasing instead of raymarch speckle)
    float pxBase = 2.0 * uTanHalfFov / max(uScreenH, 1.0);
    vec3 ringCol = vec3(0.0);
    vec3 wakeCol = vec3(0.0);
    if (cellCount > 0.5 && cellDia > 0.01) {
        float sA = md + nd * t0;
        float sB = md + nd * t1;
        int iLo = int(floor((min(sA, sB) / uLength - cellStart) / cellSpacing)) - 1;
        int iHi = int(ceil((max(sA, sB) / uLength - cellStart) / cellSpacing)) + 1;
        iLo = max(iLo, 0);
        iHi = min(iHi, int(cellCount - 0.5));
        iLo = max(iLo, iHi - 63);
        for (int ci = iLo; ci <= iHi; ci++) {
            float ti = cellStart + float(ci) * cellSpacing;
            if (ti <= 0.0 || ti >= 0.98) {
                continue;
            }
            float rti = max(0.02, mix(mouth, tipR, pow(ti, expo)));
            float px = pxBase * max(t0, 0.1);
            // rapid shock-diamond judder: each ring wobbles along the axis, in radius
            // and in brightness, at ringShakeFreq
            float shDx = 0.0;
            float shDr = 0.0;
            float shBr = 1.0;
            if (ringShake > 0.0001 || ringFlicker > 0.0001) {
                float ph = float(ci) * 2.31;
                float tp = seconds * ringShakeFreq;
                shDx = (vnoise3(vec3(ph, tp, 1.7)) - 0.5) * 2.0 * ringShake;
                shDr = (vnoise3(vec3(ph + 5.1, tp, 9.3)) - 0.5) * 2.0 * ringShake;
                shBr = 1.0 + (vnoise3(vec3(ph + 9.7, tp, 3.1)) - 0.5) * 2.0 * ringFlicker;
            }
            if (ringOn > 0.5) {
                float si = ti * uLength + ringOffset + shDx;
                if (si < 0.0 || si > uLength) {
                    si = -1000.0;   // pushed out of the plume: coverage ~ 0
                }
                float tailRi = ringTail <= 0.001 ? 1.0 : 1.0 - smoothstep(1.0 - ringTail, 1.0, ti);
                float rc = pow(max(0.0, 1.0 - ti), ringDecay) * tailRi;
                if (rc > 0.0019) {
                    float halfR = max(0.004, ringRadScale * rti) + px;
                    float halfA = max(0.004, ringWidth * ringAxScale) + px;
                    float grz = 1.0;
                    float ang0 = 0.0;
                    float d2 = ringCoverage(si, max(0.02, cellDia * rti + shDr), halfR, halfA,
                            uCamPos, rd, origin, axis, md, nd, t0, t1, grz, ang0);
                    d2 /= max(grz * grz, 0.0225);   // keep the band width on screen even
                    if (d2 < 9.0) {
                        float jag = 1.0 + ringNoise * (fbm2(vec3(ti * ringNoiseFreq * 3.0 - seconds * 1.1,
                                float(ci) * 3.7, 7.0)) - 0.5) * 2.0;
                        ringCol += (uRingColor * exp(-d2)
                                + uRingCoreColor * exp(-d2 / (ringCoreW * ringCoreW)) * 0.5)
                                * ringBright * rc * jag * shBr;
                    }
                }
            }
            if (wakeOn > 0.5) {
                float tailWi = wakeTail <= 0.001 ? 1.0 : 1.0 - smoothstep(1.0 - wakeTail, 1.0, ti);
                float wc = pow(max(0.0, 1.0 - ti), wakeDecay) * tailWi;
                if (wc > 0.003) {
                    float wr = rti * wakeDia;
                    float halfR = max(0.02, wakeWidth * wr) + px;
                    float halfA = max(0.02, wakeLen * uLength * 0.16 * wakeAxScale) + px;
                    float jagW = 1.0 + wakeNoise * (fbm2(vec3(ti * wakeNoiseFreq * 3.0 - seconds * 1.3,
                            float(ci) * 1.9, 2.2)) - 0.5) * 2.0;
                    for (int j = 1; j <= 3; j++) {
                        float f = float(j) / 3.0;
                        float si = ti * uLength + wakeOffset + shDx + wakeLen * uLength * 0.40 * f;
                        if (si < 0.0 || si > uLength) {
                            si = -1000.0;
                        }
                        float grzW = 1.0;
                        float angW = 0.0;
                        float d2 = ringCoverage(si, wr, halfR, halfA,
                                uCamPos, rd, origin, axis, md, nd, t0, t1, grzW, angW);
                        d2 /= max(grzW * grzW, 0.04);
                        wakeCol += uWakeColor * exp(-d2) * (d2 < 16.0 ? 1.0 : 0.0)
                                * wakeBright * wc * jagW * (1.0 - f * 0.55) * shBr;
                    }
                }
            }
        }
    }
    acc += (ringCol * 0.20 + wakeCol * 0.10) * globalOpacity * uIntensity;

    fragColor = vec4(acc * exposure * masterOn, 1.0);
}
