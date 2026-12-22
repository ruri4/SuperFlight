#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform CountdownParams {
    vec4 P0; // xy=uRes, z=uVignette, w=uFlash
    vec4 P1; // x=uHalo, y=uStarStrength, z=uStarSize, w=float(uMode)
    vec4 P2; // xyz=uStarA, w=uMono
    vec4 P3; // xyz=uStarB, w=uSeed
    vec4 P4; // xyz=uFocus, w=uInkThreshold
    vec4 P5; // x=uInkSoftness, y=uInkSmear, z=uInkContrast, w=uInkEdge
    vec4 P6; // x=uInkEmit, y=uAlphaMask, zw=uModelCenter
    vec4 P7; // x=uModelScale, y=uInvert, z=uRayWidth, w=uRayRough
    vec4 P8; // x=uFlare, y=uBodyMask, z=uSpin, w=uStarFrame
    vec4 P9; // xyz=uTint, w=uBodyYaw
};

#define uRes P0.xy
#define uVignette P0.z
#define uFlash P0.w
#define uHalo P1.x
#define uStarStrength P1.y
#define uStarSize P1.z
#define uMode int(P1.w + 0.5)
#define uStarA P2.xyz
#define uMono P2.w
#define uStarB P3.xyz
#define uSeed P3.w
#define uFocus P4.xyz
#define uInkThreshold P4.w
#define uInkSoftness P5.x
#define uInkSmear P5.y
#define uInkContrast P5.z
#define uInkEdge P5.w
#define uInkEmit P6.x
#define uAlphaMask P6.y
#define uModelCenter P6.zw
#define uModelScale P7.x
#define uInvert P7.y
#define uRayWidth P7.z
#define uRayRough P7.w
#define uFlare P8.x
#define uBodyMask P8.y
#define uSpin P8.z
#define uStarFrame P8.w
#define uTint P9.xyz
#define uBodyYaw P9.w

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float L(vec2 uv) {
    return dot(texture(InSampler, uv).rgb, vec3(0.299, 0.587, 0.114));
}

float sdSeg(vec2 p, vec2 a, vec2 b, float r) {
    vec2 pa = p - a;
    vec2 ba = b - a;
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1.0E-5), 0.0, 1.0);
    return length(pa - ba * h) - r;
}

/** Stylised humanoid, model space: height 1, hips at the origin. */
float sdHumanoid(vec2 p) {
    vec2 d = abs(p - vec2(0.0, 0.10)) - vec2(0.115, 0.19);
    float body = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - 0.03;
    float head = length(p - vec2(0.0, 0.44)) - 0.105;
    float armL = sdSeg(p, vec2(-0.14, 0.26), vec2(-0.19, -0.02), 0.050);
    float armR = sdSeg(p, vec2(0.14, 0.26), vec2(0.19, -0.02), 0.050);
    float legL = sdSeg(p, vec2(-0.065, -0.10), vec2(-0.095, -0.46), 0.055);
    float legR = sdSeg(p, vec2(0.065, -0.10), vec2(0.095, -0.46), 0.055);
    return min(min(body, head), min(min(armL, armR), min(legL, legR)));
}

/**
 * Ink mask: 1 inside the ink, 0 outside. The body path is analytic, so it does not depend on the
 * world at all and its normals are exact. The frame path is the adaptive threshold fallback.
 */
float M(vec2 uv) {
    if (uBodyMask > 0.5) {
        vec2 p = (uv - uModelCenter) / max(uModelScale, 0.001);
        p.y = -p.y;
        float cs = cos(uBodyYaw), sn = sin(uBodyYaw);
        p = vec2(p.x * cs - p.y * sn, p.x * sn + p.y * cs);
        p.x *= uRes.x / max(uRes.y, 1.0);
        float d = sdHumanoid(p);
        return 1.0 - smoothstep(-0.006, 0.006, d);
    }
    vec2 probe = (1.0 / uRes) * 20.0;
    float la = 0.25 * (L(uv + vec2(probe.x, 0.0)) + L(uv - vec2(probe.x, 0.0))
            + L(uv + vec2(0.0, probe.y)) + L(uv - vec2(0.0, probe.y)));
    float band = mix(0.006, 0.10, clamp(uInkThreshold, 0.0, 1.0));
    return 1.0 - smoothstep(la - band, la + band, L(uv));
}

float crossStar(vec2 d) {
    float ax = exp(-abs(d.x) * 210.0) * exp(-abs(d.y) * 3.0);
    float ay = exp(-abs(d.y) * 210.0) * exp(-abs(d.x) * 3.0);
    float core = exp(-dot(d, d) * 2000.0);
    return core * 2.6 + ax + ay;
}

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

vec3 starAt(vec3 p, float aspect) {
    if (p.z <= 0.0) {
        return vec3(0.0);
    }
    vec2 d = (texCoord - p.xy) * vec2(aspect, 1.0) * uStarSize;
    return vec3(0.74, 0.88, 1.0) * crossStar(d);
}

void main() {
    float aspect = uRes.x / max(uRes.y, 1.0);

    // Everything is measured from the pilot, not from the screen centre: with a shoulder camera
    // they sit well off centre, so a centred vignette frames empty sky.
    vec2 centre = uFocus.z > 0.0 ? uFocus.xy : vec2(0.5);
    vec2 d = (texCoord - centre) * vec2(aspect, 1.0);
    float r = length(d) * 2.0;

    if (uMode == 0) {
        // Closing vignette around the pilot.
        float a = uVignette * smoothstep(0.30, 1.25, r);
        fragColor = vec4(0.0, 0.0, 0.0, a);
    } else if (uMode == 1) {
        // The hit frame: a hard white wash over everything.
        fragColor = vec4(1.0, 1.0, 1.0, uFlash);
    } else if (uMode == 5) {
        // Solid card behind the star field. Polarity flips with the strobe.
        fragColor = vec4(vec3(uInvert), uMono);
    } else if (uMode == 7) {
        // Anamorphic style cross flares, the thing that reads as "Nakamura flash": a bright core
        // with a long horizontal and a shorter vertical streak, several of them scattered, plus
        // one anchored on the pilot with the longest streak.
        vec2 q = (texCoord - 0.5) * vec2(aspect, 1.0);
        float acc = 0.0;
        for (int i = 0; i < 6; i++) {
            float fi = float(i);
            vec2 c = i == 0
                    ? (uModelCenter - 0.5) * vec2(aspect, 1.0)
                    : vec2((hash11(fi * 3.17 + 1.7) - 0.5) * aspect * 1.25,
                           (hash11(fi * 7.31 + 4.1) - 0.5) * 1.05);
            float core = mix(60.0, 260.0, hash11(fi * 2.23 + 9.1));
            float hLen = i == 0 ? 0.90 : mix(0.12, 0.48, hash11(fi * 5.51 + 2.4));
            float vLen = i == 0 ? 0.34 : mix(0.05, 0.20, hash11(fi * 8.83 + 6.2));
            float thick = mix(90.0, 210.0, hash11(fi * 4.41 + 3.3));
            float ang = hash11(fi * 6.61 + 5.5) * 0.6 - 0.3;
            float cs = cos(ang), sn = sin(ang);
            vec2 p = (texCoord - c - 0.5) * vec2(aspect, 1.0);
            vec2 pr = vec2(p.x * cs - p.y * sn, p.x * sn + p.y * cs);
            float corePart = exp(-dot(pr, pr) * core);
            float hh = exp(-abs(pr.y) * thick) * exp(-abs(pr.x) / hLen);
            float vv = exp(-abs(pr.x) * thick) * exp(-abs(pr.y) / vLen);
            acc += corePart * 1.9 + hh * 1.15 + vv * 0.60;
        }
        fragColor = vec4(vec3(0.93, 0.96, 1.0) * acc * uFlare * uMono, 1.0);
    } else if (uMode == 8) {
        // Three opening frames, ordered left, right, centre, each with one big and one small four
        // pointed star. The star is a distance field so it keeps a crisp outline, with only a
        // modest halo - pure Gaussian falloffs turned it into a featureless white blob.
        vec2 q = (texCoord - 0.5) * vec2(aspect, 1.0);
        float side = uStarFrame < 0.5 ? -0.29 : (uStarFrame < 1.5 ? 0.29 : 0.0);
        vec2 bigCentre = vec2(side * aspect, 0.05);
        vec2 smallCentre = bigCentre + vec2(-0.16 * aspect, -0.26);

        float acc = 0.0;
        for (int s = 0; s < 2; s++) {
            vec2 c = s == 0 ? bigCentre : smallCentre;
            float sz = s == 0 ? 0.42 : 0.16;
            vec2 p = (q - c) / sz;
            float rot = uSpin * 0.12 + (s == 0 ? 0.0 : 0.6);
            float cs = cos(rot), sn = sin(rot);
            vec2 pr = vec2(p.x * cs - p.y * sn, p.x * sn + p.y * cs);

            float r = length(pr);
            float a4 = atan(pr.y, pr.x);
            // Thin spikes (high exponent) with an almost zero waist, plus a compact glowing core.
            // Verified offline before shipping: four long needles, not four petals.
            float lobe = pow(abs(cos(a4 * 2.0)), 20.0);
            float radius = 0.015 + 0.985 * lobe;
            float qq = r / max(radius, 0.001);
            float body = 1.0 - smoothstep(0.94, 1.0, qq);
            float coreDisc = 1.0 - smoothstep(0.14, 0.24, r);
            float glow = exp(-qq * 2.0) * 0.16 * (0.35 + 0.65 * lobe);
            acc += body + coreDisc * 0.9 + glow;
        }
        fragColor = vec4(vec3(1.0) * clamp(acc, 0.0, 1.0) * uMono, 1.0);
    } else if (uMode == 6) {
        // Star field, modelled on the reference material: a black frame scattered with white
        // spiky stars of different sizes, some sharp and some defocused, plus a few long thick
        // light streaks. No frame capture involved.
        vec2 q = (texCoord - 0.5) * vec2(aspect, 1.0);
        float acc = 0.0;

        for (int i = 0; i < 11; i++) {
            float fi = float(i);
            float sx = hash11(fi * 12.7 + 0.3 + uSeed * 3.0);
            float sy = hash11(fi * 5.13 + 7.7 + uSeed * 2.0);
            // The first star sits on the pilot, the rest are scattered and staggered.
            vec2 c = i == 0
                    ? (uFocus.xy - 0.5) * vec2(aspect, 1.0)
                    : vec2((sx - 0.5) * aspect * 1.30, (sy - 0.5) * 1.10);
            float sz = i == 0
                    ? 0.34
                    : mix(0.045, 0.26, pow(hash11(fi * 3.31 + 1.9), 2.2));
            // Depth of field: some stars are sharp, others are blurred out.
            float soft = mix(0.15, 1.0, hash11(fi * 8.83 + 2.2));

            vec2 p = q - c;
            float rr = length(p) / sz;
            float ang = atan(p.y, p.x);
            float spikes = 5.0 + floor(hash11(fi * 6.17 + 4.4) * 9.0);
            // Thin needles: this is what gives the star its spiky silhouette.
            float thin = pow(abs(cos(ang * spikes * 0.5)),
                    110.0 - 70.0 * soft);
            float rays = thin * exp(-rr * (3.2 + 5.5 * soft));
            float core = exp(-rr * rr * (140.0 - 100.0 * soft));
            float halo = exp(-rr * rr * 10.0) * 0.22;
            acc += core * 2.3 + rays * 1.7 + halo;
        }

        // Long out of focus light bars crossing the frame.
        for (int i = 0; i < 5; i++) {
            float fi = float(20 + i);
            float rot = hash11(fi * 9.1 + 3.3) * 6.2831853;
            float offs = (hash11(fi * 4.7 + 8.1) - 0.5) * 1.0;
            float thick = mix(0.004, 0.014, hash11(fi * 2.9 + 5.5));
            float c = cos(rot), s = sin(rot);
            vec2 p = vec2(q.x * c - q.y * s, q.x * s + q.y * c);
            p.y -= offs;
            float bar = exp(-abs(p.y) / thick) * (1.0 - smoothstep(0.15, 0.75, abs(p.x)));
            acc += bar * 0.75;
        }

        // Polarity matched to the card: white stars on black, black stars on white.
        fragColor = vec4(vec3(1.0 - uInvert), clamp(acc, 0.0, 1.0) * uMono);
    } else if (uMode == 3) {
        // Plain inversion filter: read the copied frame and print its negative. No thresholds, no
        // dependence on brightness, so it works at noon and at night alike.
        vec3 c = texture(InSampler, texCoord).rgb;
        fragColor = vec4(vec3(1.0) - c, 1.0);
    } else if (uMode == 4) {
        // Manga impact frame, built the way the real convention works:
        //   betafrush  - the card is solid ink black with a blank disc in the middle
        //   unifrush   - chunky spikes climbing out of that blank disc
        //   shuchusen  - thin wedges converging from the frame edge, wider outside, stopping
        //                short of the blank so the centre stays empty
        const float TAU = 6.2831853;
        // Reseeded every frame, so the fan is redrawn with new lengths, widths and a small
        // rotation each frame and reads as a snapshot of this instant instead of a logo.
        float seed = uSeed * 137.0;
        vec2 d = (texCoord - centre) * vec2(aspect, 1.0);
        float rr = length(d);
        float ang = atan(d.y, d.x);
        float a01 = fract(ang / TAU + 0.5 + uSpin);

        // Concentration lines, drawn as irregular brush strokes: fewer of them, all thick, each
        // with its own width, a taper towards the rim and a broken edge.
        float lines = 0.0;
        {
            float sectors = 52.0;
            float u = a01 * sectors;
            float ui = floor(u);
            float uf = fract(u);
            float rndW = hash11(ui * 7.73 + 1.31 + seed);
            // Cubic distribution: most strokes stay modest, but the top few are very wide, which
            // is what leaves solid black masses near the centre like a drawn manga frame.
            float halfW = (0.010 + 0.16 * pow(rndW, 3.0)) * uRayWidth;
            // Thick near the pilot, thin at the rim, like a brush pulled out of the centre.
            float taper = mix(1.0, 0.15, smoothstep(0.12, 0.90, rr));
            // Broken edge: the width jumps as it travels outwards.
            float jag = mix(1.0, 0.62 + 0.38 * hash11(floor(rr * 30.0) * 3.11 + ui + seed),
                    uRayRough);
            float w = max(halfW * taper * jag, 0.002);
            // Anti alias in angle space, otherwise sub pixel strokes turn into dotted moire.
            float aa = max(fwidth(uf) * 1.5, 0.0008);
            float body = 1.0 - smoothstep(w - aa, w + aa, abs(uf - 0.5));
            float reach = 0.62 + 0.38 * hash11(ui * 5.17 + 9.0 + seed);
            float present = step(0.10, hash11(ui * 2.31 + 4.1 + seed * 0.7));
            lines = body * present * step(0.135, rr) * step(rr, reach);
        }

        // Sea urchin spikes: a second, sparser fan of fatter strokes at a different angle offset
        // and density, so the two layers do not line up into one regular fan.
        float spikes = 0.0;
        {
            float wedges = 46.0;
            float u = (a01 + 0.013) * wedges;
            float ui = floor(u);
            float uf = fract(u);
            float rndW = hash11(ui * 4.19 + 6.7 + seed * 0.9);
            float halfW = (0.006 + 0.034 * pow(rndW, 1.6)) * uRayWidth;
            float taper = mix(0.85, 0.30, smoothstep(0.16, 0.8, rr));
            float jag = mix(1.0, 0.55 + 0.45 * hash11(floor(rr * 26.0) * 5.7 + ui + seed),
                    uRayRough);
            float w = max(halfW * taper * jag, 0.002);
            float aa = max(fwidth(uf) * 1.5, 0.0008);
            float body = 1.0 - smoothstep(w - aa, w + aa, abs(uf - 0.5));
            float start = 0.15;
            float end = start + 0.18 + 0.62 * hash11(ui * 3.71 + 1.7 + seed * 1.3);
            float present = step(0.55, hash11(ui * 8.13 + 2.9 + seed));
            spikes = body * present * step(start, rr) * step(rr, end);
        }

        // No rosette and no ring: the high frequency cross terms aliased into concentric moire
        // rings and turned the centre into an eye. The blank disc stays empty on purpose.
        float mask = clamp(lines * 0.95 + spikes, 0.0, 1.0);
        fragColor = vec4(vec3(1.0 - uInvert) * uTint, mask * uMono);
    } else {
        // Additive glow hugging the pilot, plus the pair of stars at the feet.
        float halo = exp(-r * r * 3.4) * uHalo;
        vec3 glow = vec3(0.55, 0.72, 1.0) * halo
                  + (starAt(uStarA, aspect) + starAt(uStarB, aspect)) * uStarStrength;
        fragColor = vec4(glow, 1.0);
    }
}
