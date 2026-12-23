#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform HudParams {
    vec4 P0;
    vec4 P1;
    vec4 P2;
    vec4 P3;
};

layout(location = 0) in vec2 local;
layout(location = 0) out vec4 fragColor;

const float TWO_PI = 6.28318530718;

float sanitize(float v) {
    return (v == v) ? clamp(v, 0.0, 1.0) : 0.0;
}

float sdTriangle(vec2 p, vec2 p0, vec2 p1, vec2 p2) {
    vec2 e0 = p1 - p0;
    vec2 e1 = p2 - p1;
    vec2 e2 = p0 - p2;
    vec2 v0 = p - p0;
    vec2 v1 = p - p1;
    vec2 v2 = p - p2;
    vec2 pq0 = v0 - e0 * clamp(dot(v0, e0) / max(dot(e0, e0), 1.0e-6), 0.0, 1.0);
    vec2 pq1 = v1 - e1 * clamp(dot(v1, e1) / max(dot(e1, e1), 1.0e-6), 0.0, 1.0);
    vec2 pq2 = v2 - e2 * clamp(dot(v2, e2) / max(dot(e2, e2), 1.0e-6), 0.0, 1.0);
    float s = sign(e0.x * e2.y - e0.y * e2.x);
    vec2 d = min(min(vec2(dot(pq0, pq0), s * (v0.x * e0.y - v0.y * e0.x)),
                     vec2(dot(pq1, pq1), s * (v1.x * e1.y - v1.y * e1.x))),
                     vec2(dot(pq2, pq2), s * (v2.x * e2.y - v2.y * e2.x)));
    return -sqrt(max(d.x, 0.0)) * sign(d.y);
}

void over(inout vec4 acc, vec3 col, float a) {
    float sa = clamp(a, 0.0, 1.0);
    acc.rgb = col * sa + acc.rgb * (1.0 - sa);
    acc.a = sa + acc.a * (1.0 - sa);
}

void main() {
    float radius = max(P0.z, 1.0);
    float r = length(local);
    float px = max(fwidth(r), 0.75);
    float themeAlpha = sanitize(P1.a);
    float red = sanitize(P2.z);
    float terrainOn = sanitize(P2.w);
    vec3 themeCol = P1.rgb;
    vec3 driveCol = mix(themeCol, vec3(1.0, 0.42, 0.28), red * 0.7);

    vec4 acc = vec4(0.0);

    // Dark radar glass backing with radial vignette.
    float inside = sanitize(1.0 - smoothstep(radius - 0.75, radius + 0.75, r));
    float vignette = smoothstep(radius * 0.55, radius, r);
    vec3 glassCol = vec3(0.025, 0.045, 0.065) * mix(1.0, 0.55, vignette);
    float glassA = vignette * inside * 0.16;
    over(acc, glassCol, glassA);

    // Clockwise phosphor sweep wedge, angle measured clockwise from up.
    float headFrac = fract(P2.x * P3.y / TWO_PI);
    float angFrac = (r > 1.0e-4) ? fract(atan(local.x, -local.y) / TWO_PI) : 0.0;
    float lag = fract(headFrac - angFrac);
    float tailLen = 0.18;
    float sweepTail = 0.0;
    if (lag < tailLen) {
        float t = 1.0 - lag / tailLen;
        sweepTail = t * t;
    }
    float leadLine = 1.0 - smoothstep(0.0, 0.006, lag);
    float sweepA = (sweepTail * 0.10 + leadLine * 0.12) * inside;
    over(acc, mix(themeCol, vec3(1.0), leadLine * 0.35), sweepA);

    float aa = px * 0.5;
    float aaTick = px * 0.5;

    // Inner range rings.
    for (int i = 1; i <= 2; i++) {
        float rc = radius * (float(i) / 3.0);
        float ringCov = 1.0 - smoothstep(0.45 - aa, 0.45 + aa, abs(r - rc));
        over(acc, driveCol, ringCov * 0.26 * (1.0 + red * 0.25));
    }

    // Center crosshair ticks.
    float lx = abs(local.x);
    float ly = abs(local.y);
    float nearX = smoothstep(2.5, 3.5, lx) * (1.0 - smoothstep(6.5, 7.5, lx));
    float nearY = smoothstep(2.5, 3.5, ly) * (1.0 - smoothstep(6.5, 7.5, ly));
    float lineX = 1.0 - smoothstep(0.55 - aaTick, 0.55 + aaTick, ly);
    float lineY = 1.0 - smoothstep(0.55 - aaTick, 0.55 + aaTick, lx);
    over(acc, driveCol, sanitize(max(lineX * nearX, lineY * nearY)) * 0.16);

    // Short cardinal ticks crossing the inner range rings.
    float axisNear = 1.0 - smoothstep(0.55 - aaTick, 0.55 + aaTick, min(lx, ly));
    float ringTicks = 0.0;
    for (int i = 1; i <= 2; i++) {
        float rc = radius * (float(i) / 3.0);
        float band = smoothstep(rc - 2.5, rc - 1.5, r) * (1.0 - smoothstep(rc + 1.5, rc + 2.5, r));
        ringTicks = max(ringTicks, band);
    }
    over(acc, driveCol, sanitize(axisNear * ringTicks) * 0.16);

    // Forward 45-degree FOV cone lines.
    float diagDist = abs(abs(local.x) + local.y) * 0.70710678;
    float coneMask = (local.y < -2.0) ? (1.0 - smoothstep(0.35, 1.0, diagDist)) : 0.0;
    coneMask *= smoothstep(3.0, 12.0, r) * (1.0 - smoothstep(radius - 5.0, radius - 1.0, r));
    over(acc, driveCol, sanitize(coneMask) * 0.16);

    // World-aligned compass ticks: atan(east, north) puts North at angle 0.
    vec2 northDir = vec2(sin(P0.w), cos(P0.w));
    vec2 eastDir = vec2(-northDir.y, northDir.x);
    vec2 wDir = vec2(dot(local, eastDir), dot(local, northDir));
    float wa = (length(wDir) > 1.0e-4) ? atan(wDir.x, wDir.y) : 0.0;
    float aStep = 0.5235987756;
    float kk = mod(floor(wa / aStep + 0.5), 12.0);
    float da = mod(wa + aStep * 0.5, aStep) - aStep * 0.5;
    float perp = abs(da) * r;
    float tickMask = 1.0 - smoothstep(0.5 - aaTick, 0.5 + aaTick, perp);
    float isCard = (mod(kk, 3.0) < 0.5) ? 1.0 : 0.0;
    float isNorth = (kk < 0.5) ? 1.0 : 0.0;
    float tickLen = mix(3.5, 5.5, isCard);
    float outerTick = radius - 1.5;
    float innerTick = outerTick - tickLen;
    float radialBand = smoothstep(innerTick - 0.5, innerTick + 0.5, r) * (1.0 - smoothstep(outerTick - 0.5, outerTick + 0.5, r));
    float compass = sanitize(tickMask * radialBand);
    vec3 tickCol = mix(driveCol, vec3(1.0), isNorth * 0.85);
    float tickA = mix(mix(0.32, 0.55, isCard), 0.85, isNorth);
    over(acc, tickCol, compass * tickA);

    // Outer bezel ring with soft glow.
    float bezelThick = max(P3.x, 1.0);
    float halfB = bezelThick * 0.5;
    float bezelDist = abs(r - radius);
    float bezel = 1.0 - smoothstep(halfB - aa, halfB + aa, bezelDist);
    float glowDist = max(bezelDist - halfB, 0.0);
    float glow = (1.0 - smoothstep(0.0, 2.5, glowDist)) * 0.16;
    over(acc, driveCol, max(bezel, glow) * (1.0 + red * 0.25));

    // Centered player chevron pointing up, with dark outline halo.
    float outerSd = sdTriangle(local, vec2(0.0, -4.5), vec2(-3.8, 3.2), vec2(3.8, 3.2));
    float innerSd = sdTriangle(local, vec2(0.0, 0.0), vec2(-2.5, 4.4), vec2(2.5, 4.4));
    float chevronSd = max(outerSd, -innerSd);
    float chevronFill = 1.0 - smoothstep(-0.5, 0.5, chevronSd);
    float chevronOutline = 1.0 - smoothstep(0.0, 1.25, chevronSd);
    over(acc, vec3(0.01, 0.02, 0.03), chevronOutline * 0.85);
    over(acc, vec3(1.0, 0.98, 0.95), chevronFill);

    if (acc.a < 0.002) {
        discard;
    }
    vec3 color = clamp(acc.rgb / max(acc.a, 1.0e-4), 0.0, 1.0);
    float alpha = sanitize(acc.a * themeAlpha);
    if (alpha < 0.002) {
        discard;
    }

    float off = clamp(P2.y, 0.0, 1.0);
    float offOn = step(0.001, off);
    color = mix(color, vec3(1.0, 0.03, 0.02), offOn);
    alpha *= mix(1.0, off, offOn);
    fragColor = vec4(color, alpha);
}
