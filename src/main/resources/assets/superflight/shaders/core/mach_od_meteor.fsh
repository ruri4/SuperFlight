#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uDepthTex;

layout(std140) uniform OdMeteorParams {
    vec4 P0;  // xyz=uCamPos, w=uTanHalfFov
    vec4 P1;  // xyz=uCamRight, w=uAspect
    vec4 P2;  // xyz=uCamUp, w=uTime
    vec4 P3;  // xyz=uCamForward, w=uRamp
    vec4 P4;  // xyz=uHead, w=uS
    vec4 P5;  // xyz=uAxis, w=uBendPow
    vec4 P6;  // xyz=uBendVec, w=uBendTail
    vec4 P7;  // x=uExit, y=uExitFade, z=uWarm, w=uFlare
    vec4 P8;  // x=uFlareSize, y=uFlareBright, z=uFirstPerson, w=uHoleRadius
    vec4 P9;  // x=uHoleFeather, y=uHoleMin, z=float(uUseDepth), w=0
    vec4 P10; // xy=uScreen, z=uProj22, w=uProj32
};

#define uCamPos P0.xyz
#define uTanHalfFov P0.w
#define uCamRight P1.xyz
#define uAspect P1.w
#define uCamUp P2.xyz
#define uTime P2.w
#define uCamForward P3.xyz
#define uRamp P3.w
#define uHead P4.xyz
#define uS P4.w
#define uAxis P5.xyz
#define uBendPow P5.w
#define uBendVec P6.xyz
#define uBendTail P6.w
#define uExit P7.x
#define uExitFade P7.y
#define uWarm P7.z
#define uFlare P7.w
#define uFlareSize P8.x
#define uFlareBright P8.y
#define uFirstPerson P8.z
#define uHoleRadius P8.w
#define uHoleFeather P9.x
#define uHoleMin P9.y
#define uUseDepth int(P9.z + 0.5)
#define uScreen P10.xy
#define uProj22 P10.z
#define uProj32 P10.w

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

            const float GAIN       = 1.0;
            const float LEN        = 90.0;
            const float W_HEAD     = 0.73;
            const float W_TAIL     = 0.30;
            const float POWER      = 0.20;
            const float SOFTNESS   = 1.05;
            const float CORE_B     = 3.61;
            const float SOFT_B     = 2.37;
            const float GRAIN      = 0.85;
            const float GRAIN_SC   = 14.5;
            const float TAIL_FLOOR = 0.04;
            const float FLOW_DEN   = 3.19;
            const float FLOW_SPD   = 40.00;

            const vec3  BEAM_HEAD  = vec3(0.659, 0.925, 1.000);
            const vec3  BEAM_TAIL  = vec3(0.169, 0.333, 1.000);


            const float NEB_B       = 3.00;
            const float NEB_LEN     = 10.00;
            const float NEB_WH      = 2.76;
            const float NEB_WT      = 45.03;
            const float NEB_WAVE    = 0.35;
            const float NEB_WSPD    = 32.11;
            const float NEB_FALL    = 1.70;
            const float NEB_TEXSPD  = 10.00;
            const float NEB_NOISE   = 0.61;
            const float NEB_STRETCH = 5.75;
            const float NEB_ROLL    = 8.00;
            const float NEB_TWIST   = 11.32;
            const vec3  NEB_IN      = vec3(0.435, 0.816, 1.000);
            const vec3  NEB_OUT     = vec3(0.506, 0.443, 0.996);

            const float STAR_SIZE   = 3.96;
            const float STAR_B      = 3.83;
            const float STAR_FLICK  = 0.55;
            const float CORE_SIZE   = 1.77;
            const float RAY_H       = 9.00;
            const float RAY_V       = 7.00;
            const float RAY_WH      = 0.69;
            const float RAY_WV      = 0.33;
            const float STAR_SHARP  = 0.43;
            const float HALO_SIZE   = 1.14;
            const float HALO_B      = 1.38;
            const float HALO_SOFT   = 0.50;
            const vec3  STAR_CORE   = vec3(0.949, 0.984, 1.000);
            const vec3  STAR_HALO   = vec3(0.424, 0.718, 0.996);
            // Editor axes are X right / Y up / Z along the beam; this pass works in model space
            // (+Y nose, +Z up), so the editor offset maps through (x, z, -y).
            const vec3  STAR_OFF    = vec3(0.0, 2.7, 0.0);

            const int   PHOTON_N          = 57;
            const float PHOTON_LEN        = 1.65;
            const float PHOTON_SIZE       = 0.100;
            const float PHOTON_SPD        = 6.93;
            const float PHOTON_B          = 16.00;
            const vec3  PHOTON_COL        = vec3(0.086, 0.267, 0.996);
            const float PHOTON_GLOW       = 1.10;
            const float PHOTON_GLOW_SIZE  = 0.61;
            const float PHOTON_GLOW_STRETCH = 3.00;
            const vec3  PHOTON_OFF        = vec3(0.00, 0.00, -3.50);
            const float PHOTON_TRAVEL     = 3.99;
            const float PHOTON_ANGLE      = 8.90;
            const float PHOTON_ANGLE_RAND = 1.00;
            const float PHOTON_SIZE_RAND  = 1.00;

            float hash1(float n) {
                return fract(sin(n * 127.1 + 311.7) * 43758.5453);
            }
            float hash2(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }
            float vn2(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                return mix(mix(hash2(i), hash2(i + vec2(1.0, 0.0)), u.x),
                           mix(hash2(i + vec2(0.0, 1.0)), hash2(i + vec2(1.0, 1.0)), u.x), u.y);
            }
            float fbm2(vec2 p) {
                float t = 0.0;
                float a = 0.5;
                for (int i = 0; i < 3; i++) {
                    t += vn2(p) * a;
                    p *= 2.03;
                    a *= 0.5;
                }
                return t;
            }
            float starI(vec2 q) {
                float rr = length(q);
                vec2 ad = abs(q);
                float ang = atan(q.y, q.x);
                float coreS = exp(-rr * 30.0 / max(CORE_SIZE, 0.05)) * 1.7;
                float hray = exp(-ad.y * max(RAY_WH, 0.05) * 30.0 * STAR_SHARP)
                           * pow(max(1.0 - ad.x / max(RAY_H, 0.01), 0.0), 1.3);
                float vray = exp(-ad.x * max(RAY_WV, 0.05) * 30.0 * STAR_SHARP)
                           * pow(max(1.0 - ad.y / max(RAY_V, 0.01), 0.0), 2.2);
                float diag = pow(abs(sin(2.0 * ang)), 14.0) * exp(-rr * 6.5) * min(RAY_H, RAY_V) * 0.10;
                return coreS + hray + vray + diag;
            }

            // Turn deformation ("è½¬å¼¯éª¨éª¼"). Same skeleton the editor previews (its bendPoints()):
            //   offset(t) = (length * 0.30 + bendTail) * pow(t, bendPow)
            // applied along the lateral direction uBendVec, with t = 0 at the head (never bent) and t = 1 at the
            // beam tail. The editor shades against an 11 point polyline of that curve; the game used to
            // approximate it with one shifted point, which from the chase camera (looking almost straight down
            // the beam) looked like only the middle of the beam twisting sideways. It is a polyline again here.
            vec3 beamPoint(vec3 head, vec3 back, float t) {
                float grow = pow(clamp(t, 0.0, 1.0), max(uBendPow, 0.4));
                return head + back * (LEN * t) + uBendVec * ((LEN * 0.30 + uBendTail) * grow);
            }

            void main() {
                // The editor maps its fullscreen triangle exactly like this, see RawMeteorRenderer.
                vec2 ndc = texCoord * 2.0 - 1.0;
                vec3 rd = normalize(uCamForward
                        + uCamRight * (ndc.x * uTanHalfFov * uAspect)
                        + uCamUp * (ndc.y * uTanHalfFov));
                vec2 sc2 = vec2(ndc.x * uAspect, ndc.y) * uTanHalfFov;
                // Distance along this view ray to the closest point of the whole meteor rig: the GPU occlusion
                // test compares it with the opaque surface the observer already sees at this pixel.
                float nearestRt = 1.0e9;

                // The whole rig is authored around the editor camera: divide the head and the camera by
                // the same scale and the pass renders in editor units no matter how close the game camera
                // is. Directions stay untouched.
                float S = max(uS, 1.0e-4);
                vec3 camPos = uCamPos / S;
                vec3 head = uHead / S;
                vec3 back = -uAxis;
                float ramp = clamp(uRamp, 0.0, 1.5);

                // ---- closest approach to the bent beam skeleton, segment by segment like the editor ----
                float sc = 0.0;
                float dist = 1.0e9;
                vec3 pBeam = beamPoint(head, back, 0.0);
                for (int i = 0; i < 10; i++) {
                    vec3 a = beamPoint(head, back, float(i) / 10.0);
                    vec3 b = beamPoint(head, back, float(i + 1) / 10.0);
                    vec3 ab = b - a;
                    float aa = dot(ab, ab);
                    if (aa < 1.0e-8) {
                        continue;
                    }
                    vec3 w0 = a - camPos;
                    float bb = dot(ab, rd);
                    float dd = dot(ab, w0);
                    float ee = dot(rd, w0);
                    float denom = max(aa - bb * bb, 1.0e-5);
                    float sl = clamp((bb * ee - dd) / denom, 0.0, 1.0);
                    vec3 pb = a + ab * sl;
                    float rt = max(dot(pb - camPos, rd), 0.0);
                    vec3 pr = camPos + rd * rt;
                    float d = length(pr - pb);
                    if (d < dist) {
                        dist = d;
                        sc = (float(i) + sl) / 10.0;
                        pBeam = pb;
                        nearestRt = rt;
                    }
                }
                // The star / flare at the head counts as part of the rig for the occlusion distance.
                nearestRt = min(nearestRt, max(dot(head - camPos, rd), 0.0));

                vec3 accum = vec3(0.0);
                float grain = fbm2(vec2(sc * GRAIN_SC - uTime * FLOW_SPD * 0.30, dist * 2.2 + uTime * 0.12));
                float grainAmt = mix(1.0, 0.30 + 1.55 * grain, clamp(GRAIN, 0.0, 1.5) * 0.85);

                // ---- main beam ----
                float width = mix(W_HEAD, W_TAIL, pow(sc, 0.65));
                float safeW = max(width, 1.0e-4);
                float soft = exp(-pow(dist / (safeW * (1.0 + SOFTNESS * 2.2)), 2.0));
                float core = exp(-pow(dist / (safeW * 0.22), 2.0));
                float life = mix(pow(1.0 - sc, POWER), TAIL_FLOOR, smoothstep(0.72, 1.0, sc));
                life *= 1.0 - smoothstep(0.975, 1.0, sc);
                float band = 0.5 + 0.5 * sin(sc * FLOW_DEN * 6.2831 - uTime * FLOW_SPD * 2.2);
                float breathe = 1.0 + 0.10 * sin(sc * 12.0 - uTime * FLOW_SPD * 3.1);
                vec3 beamCol = mix(BEAM_HEAD, BEAM_TAIL, clamp(sc, 0.0, 1.0));
                beamCol = mix(beamCol, vec3(1.0, 0.66, 0.30), uWarm);
                vec3 white = mix(beamCol, vec3(1.0), 0.6 * smoothstep(0.5, 0.0, sc));
                accum += white * ((soft * SOFT_B + core * CORE_B) * life * grainAmt * breathe
                        * (0.55 + 0.75 * band)) * ramp;

                // ---- conical nebula: can run far past the beam tail ----
                float nebLen = LEN * max(NEB_LEN, 0.05);
                float nebT = sc;
                float nebDist = dist;
                if (nebLen > LEN * 1.001) {
                    // Extend off the last segment of the bent skeleton, exactly like the editor's
                    // bendPoints()[10] - bendPoints()[9] direction, so a turning beam hands over to the haze
                    // without a kink.
                    vec3 tdir = normalize(beamPoint(head, back, 1.0) - beamPoint(head, back, 0.9) + vec3(1.0e-6));
                    vec3 extA = beamPoint(head, back, 1.0);
                    vec3 extB = extA + tdir * (nebLen - LEN);
                    vec3 eab = extB - extA;
                    vec3 ew0 = extA - camPos;
                    float ea = dot(eab, eab);
                    float eb = dot(eab, rd);
                    float ed = dot(eab, ew0);
                    float ee = dot(rd, ew0);
                    float eden = max(ea - eb * eb, 1.0e-5);
                    float es = clamp((eb * ee - ed) / eden, 0.0, 1.0);
                    vec3 epb = extA + eab * es;
                    float ert = max(dot(epb - camPos, rd), 0.0);
                    vec3 epr = camPos + rd * ert;
                    float edist = length(epr - epb);
                    float tExt = (LEN + es * (nebLen - LEN)) / nebLen;
                    float tBeamPart = sc * LEN / nebLen;
                    if (edist < nebDist) {
                        nebDist = edist;
                        nebT = tExt;
                    } else {
                        nebT = tBeamPart;
                    }
                    nearestRt = min(nearestRt, ert);
                }
                float coneR = max(mix(NEB_WH, NEB_WT, pow(clamp(nebT, 0.0, 1.0), 0.65)), 1.0e-3);
                // Ripples: a travelling wave along the cone. Coherent (a sine, not noise), so the amplitude
                // can be turned up without tearing the silhouette apart.
                float ripple = sin(nebT * 8.0 - uTime * NEB_WSPD * 0.75);
                float radialN = nebDist / (coneR * max(0.30, 1.0 + NEB_WAVE * 0.22 * ripple));
                float neb = exp(-pow(radialN, 2.1)) * pow(max(1.0 - nebT, 0.0), NEB_FALL);
                // Streaming lanes. The radial frequency is FIXED and only the axial one is divided by the
                // stretch, so a high stretch gives long unbroken lanes instead of a 17-band moire that
                // averages back into a smooth glow. The drift is radial on purpose: from the chase camera
                // the beam axis is the view axis, so axial travel is depth and cannot be seen - the lanes
                // racing outwards across the cone is what reads as air rushing past. Same math as the editor.
                float nebStretch = clamp(NEB_STRETCH, 1.0, 10.0);
                float nebFlowT = uTime * NEB_TEXSPD;
                // Airflow streaks in world units: one noise cell ~50 æ ¼ along the beam, grain stretched
                // along the axis, scroll in cells per second so the streaks actually race towards the
                // tail. Two layers at different speeds give the shear.
                float nebAxial = nebT * nebLen * 0.020 / nebStretch;
                // Roll: azimuth of the ray's closest point around the beam axis, sampled on a circle
                // (seamless, atan2 wraps) and advanced by time, so the twist pattern spins. It displaces
                // the radial texture coordinate, so the streaks are helical and the helix rotates.
                // Screen space azimuth around the head (a closest-point azimuth clamps at the beam
                // tail and tears the texture just past it, which is exactly where the twist showed up).
                vec3 relH = head - camPos;
                float zcH = max(dot(relH, uCamForward), 0.05);
                vec2 nebHeadScr = vec2(dot(relH, uCamRight), dot(relH, uCamUp)) / zcH;
                vec2 dirScr = sc2 - nebHeadScr;
                float nebAng = atan(dirScr.y, dirScr.x + 1.0e-6);
                float rollA = uTime * NEB_ROLL;
                vec2 cir = vec2(cos(nebAng + rollA), sin(nebAng + rollA));
                float angN = fbm2(cir * 2.40 + vec2(nebAxial * 0.50, 1.30));
                float nebRadC = radialN * 5.0 + (angN - 0.4375) * NEB_TWIST;
                float nebWarp = fbm2(vec2(nebRadC * 0.60 + 11.0, nebAxial * 0.45 - nebFlowT * 0.22));
                float nebShift = (nebWarp - 0.4375) * 1.0;
                float nebN1 = fbm2(vec2(nebAxial - nebFlowT * 0.85 + nebShift * 0.55,
                                        nebRadC + nebShift * 1.60 - nebFlowT * 0.12));
                float nebN2 = fbm2(vec2(nebAxial * 2.30 - nebFlowT * 1.25 + 7.0 + nebShift * 1.10,
                                        nebRadC * 2.10 + nebShift * 2.40 + 3.3));
                float nebTex = clamp(((nebN1 * 0.64 + nebN2 * 0.36) - 0.4375) * 2.2 + 0.5, 0.0, 1.0);
                neb *= 1.0 + NEB_NOISE * (-0.80 + 1.30 * nebTex);
                vec3 nebCol = mix(NEB_IN, NEB_OUT, clamp(radialN, 0.0, 1.0));
                nebCol = mix(nebCol, vec3(1.0, 0.72, 0.36), uWarm);
                accum += nebCol * neb * NEB_B * ramp;


                // ---- star head: world sized like the editor, cross rays aligned with the body ----
                vec3 starPos = head + STAR_OFF;
                vec3 rel = starPos - camPos;
                float z = max(dot(rel, uCamForward), 0.05);
                vec2 headScr = vec2(dot(rel, uCamRight), dot(rel, uCamUp)) / z;
                vec2 dv = (sc2 - headScr) / max(STAR_SIZE / z, 1.0e-5);
                vec2 bodyUp = vec2(0.0, 1.0);
                {
                    vec3 relU = (starPos + vec3(0.0, 0.0, 2.0)) - camPos;
                    float zU = max(dot(relU, uCamForward), 0.05);
                    vec2 scrU = vec2(dot(relU, uCamRight), dot(relU, uCamUp)) / zU;
                    vec2 dirU = scrU - headScr;
                    if (dot(dirU, dirU) > 1.0e-9) {
                        bodyUp = normalize(dirU);
                    }
                }
                // rotate into the body frame: rolling banks rolls the star with the aircraft
                vec2 starQ = vec2(dv.x * bodyUp.y - dv.y * bodyUp.x,
                                  dv.x * bodyUp.x + dv.y * bodyUp.y);
                float pr = length(starQ);
                if (pr < 50.0) {
                    float halo = exp(-pow(pr / max(HALO_SIZE * 1.2, 0.05), max(HALO_SOFT, 0.3)));
                    // Same grain sample that flickers the beam at the head, so the cross blinks with it.
                    float headGrain = fbm2(vec2(-uTime * FLOW_SPD * 0.30, uTime * 0.12 + 4.7));
                    float starFlick = mix(1.0, 0.30 + 1.45 * headGrain, STAR_FLICK);
                    vec3 starCoreCol = mix(STAR_CORE, vec3(1.0, 0.82, 0.45), uWarm * 0.85);
                    vec3 starHaloCol = mix(STAR_HALO, vec3(1.0, 0.72, 0.35), uWarm);
                    accum += starCoreCol * starI(starQ) * STAR_B * starFlick * ramp;
                    accum += starHaloCol * halo * HALO_B * STAR_B * 0.55 * starFlick * ramp;
                }

                // ---- ignition flare (browser demo): a NEW, much bigger glow with no cut-off at all ----
                // The star block above is clipped at pr < 50 and its halo saturates at the top of its range, so
                // scaling it produced a hard edged ball. This is a separate exponential falloff on a much larger
                // radius, in the same world sized units as pr, so it stays soft at any distance.
                if (uFlare > 0.001) {
                    float fr = pr / max(uFlareSize, 1.0);
                    float softF = exp(-fr * 1.35) + 0.45 * exp(-fr * 0.45) + 0.22 * exp(-fr * 0.12);
                    float coreF = exp(-fr * fr * 6.0);
                    vec3 flareCol = mix(vec3(1.0, 0.50, 0.14), vec3(1.0, 0.97, 0.90),
                                        clamp(coreF * 1.5, 0.0, 1.0));
                    accum += flareCol * softF * uFlare * uFlareBright * ramp;
                }

                // ---- photons: debris ejected from the head in a cone ----
                // Chips used to travel along the beam with only a sideways nudge, so every trail ran
                // parallel to it. Each chip now picks an ejection angle and runs along that ray, with its
                // streak drawn along its own motion direction.
                int pn = int(clamp(PHOTON_N, 0, 80));
                vec3 paxis = normalize(back + vec3(1.0e-6));
                vec3 pn1 = normalize(cross(paxis, abs(paxis.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)));
                vec3 pn2 = cross(paxis, pn1);
                float pAng = clamp(PHOTON_ANGLE, 0.0, 90.0) * 0.01745329;
                for (int i = 0; i < PHOTON_N; i++) {
                    float fi = float(i);
                    float hs = hash1(fi * 3.1 + 1.7);
                    float hb = hash1(fi * 11.9 + 8.3);
                    // Re-roll per emission cycle so a small count still fires in fresh directions.
                    float lifeT = hs + uTime * PHOTON_SPD * (0.35 + 0.8 * hb);
                    float cyc = floor(lifeT);
                    float ph = lifeT - cyc;
                    float ha = hash1(cyc * 2.71 + fi * 7.3 + 4.1);
                    float hc = hash1(cyc * 4.13 + fi * 17.1 + 2.9);
                    float hd = hash1(cyc * 5.77 + fi * 23.7 + 6.7);
                    float he = hash1(cyc * 7.31 + fi * 29.3 + 1.3);
                    float az = hd * 6.28318;
                    vec3 dirW = pn1 * cos(az) + pn2 * sin(az);
                    float ang = pAng * mix(0.35, 1.35, he)
                            * (1.0 + (hc - 0.5) * 2.0 * PHOTON_ANGLE_RAND);
                    ang = clamp(ang, 0.0, 1.55329);
                    vec3 dir3 = normalize(paxis * cos(ang) + dirW * sin(ang));
                    float distP = ph * LEN * PHOTON_TRAVEL;
                    vec3 pos3 = head + PHOTON_OFF + dir3 * distP;
                    vec3 rp = pos3 - camPos;
                    float rz = max(dot(rp, uCamForward), 0.05);
                    vec2 pw = vec2(dot(rp, uCamRight), dot(rp, uCamUp)) / rz;
                    vec2 dd = (sc2 - pw) * rz;
                    vec2 cdir = vec2(dot(dir3, uCamRight) * uAspect, dot(dir3, uCamUp));
                    if (dot(cdir, cdir) < 1.0e-9) cdir = vec2(0.0, 1.0);
                    cdir = normalize(cdir);
                    float along = dot(dd, cdir);
                    float across = dot(dd, vec2(-cdir.y, cdir.x));
                    float lenRnd = mix(1.0 - PHOTON_SIZE_RAND, 1.0 + PHOTON_SIZE_RAND, hc);
                    float widRnd = mix(1.0 - PHOTON_SIZE_RAND, 1.0 + PHOTON_SIZE_RAND, ha);
                    float len = max(PHOTON_LEN * (0.35 + 1.30 * hc) * lenRnd, 1.0e-3);
                    float wid = max(PHOTON_SIZE * (0.35 + 1.30 * ha) * widRnd, 1.0e-3);
                    float ptail = exp(-pow((along + len * 0.45) / (len * 0.30), 2.0));
                    float phead = exp(-pow((along + len * 0.9) / (wid * 1.6), 2.0));
                    float pg = (ptail * 0.85 + phead * 1.6) * exp(-pow(across / wid, 2.0));
                    float plife = smoothstep(0.0, 0.06, ph) * (1.0 - smoothstep(0.86, 1.0, ph));
                    float glowR = max(PHOTON_GLOW_SIZE * (0.5 + 0.9 * he), 1.0e-3);
                    float glowA = along / (glowR * max(PHOTON_GLOW_STRETCH, 1.0));
                    float glowC = across / glowR;
                    float glow = exp(-(glowA * glowA + glowC * glowC));
                    accum += PHOTON_COL * (pg * plife * PHOTON_B * ramp);
                    accum += mix(PHOTON_COL, vec3(1.0), 0.45) * (glow * plife * PHOTON_GLOW * ramp);
                }

                // ---- OVERDRIVE exit burst: warm up, shockwave ring, full screen flash (browser demo) ----
                if (uExit >= 0.0) {
                    float e = 0.55;
                    float t = clamp(uExit, 0.0, e);
                    float p1 = e * 0.30;
                    float p2 = e * 0.12;
                    float warm = 0.0;
                    float bulge = 1.0;
                    float shock = 0.0;
                    float shockR = 0.0;
                    float flash = 0.0;
                    if (t < p1) {
                        float k = t / p1;
                        warm = k;
                        bulge = 1.0 + 0.45 * k;
                    } else if (t < p1 + p2) {
                        float k = (t - p1) / p2;
                        float kk = pow(k, 0.42);
                        warm = 1.0;
                        bulge = max(0.0, 1.45 - 3.4 * k);
                        shock = 1.0 - 0.15 * k;
                        shockR = 0.5 + 130.0 * kk;
                        flash = 0.10 + 0.5 * k;
                    } else {
                        float k = (t - p1 - p2) / max(0.001, e - p1 - p2);
                        warm = 1.0 - 0.4 * k;
                        bulge = 0.0;
                        shock = 0.85 * (1.0 - k) * (1.0 - k);
                        shockR = 130.0 + 260.0 * k;
                        flash = k;
                    }
                    accum *= bulge;
                    accum = mix(accum, accum * vec3(1.0, 0.72, 0.36), warm * 0.85);
                    float ringD = abs(pr - shockR);
                    float ring = exp(-pow(ringD / 1.2, 2.0))
                            + 0.45 * exp(-pow(abs(pr - shockR * 0.72) / (1.2 * 1.7), 2.0));
                    accum += vec3(0.65, 0.90, 1.00) * ring * shock * 1.6;
                    float angEx = atan(dv.y, dv.x);
                    float raysEx = pow(0.5 + 0.5 * sin(angEx * 9.0 + uTime * 3.0), 6.0);
                    accum += vec3(1.0, 0.92, 0.80) * flash * (0.35 + 0.65 * raysEx) * exp(-pr * 0.02) * 2.0;
                }
                accum *= uExitFade;
                accum *= GAIN;
                if (uFirstPerson > 0.001) {
                    float screenR = length((texCoord - 0.5) * vec2(uAspect, 1.0)) * 2.0;
                    float holeFade = smoothstep(uHoleRadius, uHoleRadius + uHoleFeather, screenR);
                    accum *= mix(1.0, mix(uHoleMin, 1.0, holeFade), uFirstPerson);
                }
                // ---- GPU occlusion (observer side): if the closest point of the whole rig on this view ray is
                // behind the opaque surface the observer already sees, none of the meteor can be in front of it.
                //
                // The exit burst / flare is the exception the pilot caught: it is a wide screen space flash around
                // the head, so on those pixels the beam skeleton is nowhere near and nearestRt stays at 1e9 -
                // which used to skip the test entirely and paint the flash straight through a hill. While the
                // burst is up, compare the depth of the head itself instead.
                if (uUseDepth == 1) {
                    float sampleD = texture(uDepthTex, gl_FragCoord.xy / uScreen).r;
                    if (sampleD > 0.00001) {
                        #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
                        sampleD = (sampleD - 0.5) * 2.0;
                        #endif
                        float denom = sampleD + uProj22;
                        if (abs(denom) > 1.0e-7) {
                            float sceneD = uProj32 / denom;
                            float occlRt = nearestRt;
                            if (uExit >= 0.0 || uFlare > 0.001) {
                                occlRt = max(dot(head - camPos, rd), 0.0);
                            }
                            if (occlRt < 1.0e8) {
                                float viewD = occlRt * S * max(dot(rd, uCamForward), 1.0e-3);
                                if (viewD > sceneD + 0.30 + 0.0020 * sceneD) {
                                    fragColor = vec4(0.0);
                                    return;
                                }
                            }
                        }
                    }
                }
                if (accum.r + accum.g + accum.b < 0.002) {
                    discard;
                }
                fragColor = vec4(accum, clamp(accum.r + accum.g + accum.b, 0.0, 1.0));
            }
