#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform HudParams {
    vec4 P0;
    vec4 P1;
    vec4 P2;
    vec4 P3;
    vec4 P4;
    vec4 P5;
    vec4 P6;
    vec4 P7;
    vec4 P8;
};

#define Center (P0.xy)
#define HalfSize (P0.zw)
#define Color (P1)
#define RingColor (P2)
#define Thickness (P3.x)
#define Roll (P3.y)
#define Pitch (P3.z)
#define PxPerDeg (P3.w)
#define Heading (P4.x)
#define Slip (P4.y)
#define Slide (P4.zw)
#define SuperFlow (P5.x)
#define Redness (P5.y)
#define OverGlitch (P5.z)
#define Warp (P5.w)
#define Heat (P6.x)
#define HeatAlpha (P6.y)
#define Time (P6.z)
#define Offline (P6.w)
#define SkyColor (P7)
#define OutlineScale (P8.x)

layout(location = 0) in vec2 local;
layout(location = 1) in float vFade;
layout(location = 0) out vec4 fragColor;









const vec3 ACCENT_BLUE = vec3(0.498, 0.788, 1.000);
const vec3 WARN_RED = vec3(1.000, 0.150, 0.060);
const vec3 GROUND = vec3(0.071, 0.118, 0.173);
const vec3 INK = vec3(0.031, 0.071, 0.118);
const float INK_ALPHA = 0.72;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float lightBand(float x, float t, float speedPx, float wavelengthPx, float corePx, float tailPx) {
    float phase = fract((x - t * speedPx) / wavelengthPx);
    float distToBand = min(phase, 1.0 - phase) * wavelengthPx;
    return 1.0 - smoothstep(corePx, tailPx, distToBand);
}


vec3 grade(vec3 c) {
    float g = clamp(dot(c, vec3(0.299, 0.587, 0.114)) * 1.12 + 0.02, 0.0, 1.0);
    c = mix(c, vec3(g), clamp(Warp, 0.0, 1.0));
    return mix(c, vec3(1.0, 0.55, 0.06), clamp(Heat, 0.0, 1.0));
}

float warningBeat(float t) {
    float p = fract(t * 0.8);
    float first = smoothstep(0.000, 0.018, p) * (1.0 - smoothstep(0.120, 0.165, p));
    float second = smoothstep(0.220, 0.238, p) * (1.0 - smoothstep(0.330, 0.395, p));
    return max(first, second);
}

void main() {
    vec2 p = local - Slide;
    float radius = max(4.0, min(HalfSize.x, HalfSize.y));
    float thick = max(0.6, Thickness);
    float ringDist = length(p) - radius;
    float aa = max(fwidth(ringDist), 0.6);

    
    float ring = 1.0 - smoothstep(thick * 0.5 - aa, thick * 0.5 + aa, abs(ringDist));
    
    float inner = 1.0 - smoothstep(radius - thick * 1.05 - aa, radius - thick * 1.05 + aa, length(p));

    
    float a = radians(Roll);
    vec2 dir = vec2(cos(a), -sin(a));
    vec2 nrm = vec2(sin(a), cos(a));
    // Held inside the ring, so a steep climb or dive still shows a sliver of the other side.
    float level = clamp(Pitch * PxPerDeg, -radius * 0.72, radius * 0.72);
    float slope = dot(p, nrm) - level;
    float horizon = 1.0 - smoothstep(thick * 0.5 - aa, thick * 0.5 + aa, abs(slope));
    float sky = 1.0 - smoothstep(-aa, aa, slope);
    vec3 fillRgb = mix(GROUND, SkyColor.rgb * 0.88, sky);
    float fillAlpha = inner * 0.9 * SkyColor.a;

    float inkHalf = thick * (0.5 + 0.4 * OutlineScale);
    float ringInk = 1.0 - smoothstep(inkHalf - aa, inkHalf + aa, abs(ringDist));
    float horizonInk = (1.0 - smoothstep(inkHalf - aa, inkHalf + aa, abs(slope))) * smoothstep(3.0, 6.5, abs(dot(p, dir))) * inner;
    float wingInk = (1.0 - smoothstep(inkHalf - aa, inkHalf + aa, abs(p.y)))
                  * smoothstep(3.0, 4.5, abs(p.x)) * (1.0 - smoothstep(8.0, 11.0, abs(p.x)));
    float ink = max(ringInk * Color.a, max(horizonInk, wingInk) * RingColor.a) * INK_ALPHA * step(0.001, OutlineScale);
    
    horizon *= smoothstep(3.0, 6.5, abs(dot(p, dir)));

    
    float wingY = 1.0 - smoothstep(thick * 0.5 - aa, thick * 0.5 + aa, abs(p.y));
    float wings = wingY * smoothstep(3.0, 4.5, abs(p.x)) * (1.0 - smoothstep(8.0, 11.0, abs(p.x)));
    float dotMask = 1.0 - smoothstep(1.0, 1.9, length(p));

    
    float index = (1.0 - smoothstep(thick * 0.5 - aa, thick * 0.5 + aa, abs(p.x)))
                * smoothstep(radius - 5.5, radius - 4.5, -p.y)
                * (1.0 - smoothstep(radius - 1.6, radius - 1.0, -p.y));

    
    
    float trackY = radius * 0.52;
    float trackHalf = radius * 0.40;
    float track = (1.0 - smoothstep(thick * 0.5 - aa, thick * 0.5 + aa, abs(p.y - trackY)))
                * (1.0 - smoothstep(trackHalf - aa, trackHalf + aa, abs(p.x))) * 0.60;
    float ballX = clamp(Slip / 25.0, -1.0, 1.0) * (trackHalf - 1.0);
    float ball = 1.0 - smoothstep(thick * 0.9 - aa, thick * 0.9 + aa + 0.8,
                                  length(vec2(p.x - ballX, p.y - trackY)));

    float marks = max(max(horizon * inner, wings), max(dotMask, index));
    marks = max(marks, max(track, ball));
    float ringAlpha = ring * Color.a;
    float markAlpha = marks * RingColor.a;
    float alpha = max(ringAlpha, markAlpha);
    if (max(alpha, max(ink, fillAlpha)) < 0.002) {
        discard;
    }

    
    vec3 ringRgb = Color.rgb;
    vec3 markRgb = RingColor.rgb;
    float flow = clamp(SuperFlow, 0.0, 1.0);
    float warm = clamp(Redness, 0.0, 1.0);
    if (flow > 0.001) {
        float breath = smoothstep(0.22, 0.78, 0.5 + 0.5 * sin(Time * 1.95));
        vec3 palette = mix(vec3(1.0), ACCENT_BLUE, breath);
        float grain = hash21(vec2(floor(Time * 24.0), floor(Center.x)));
        vec3 warn = mix(WARN_RED * (0.70 + 0.30 * grain), vec3(1.0), warningBeat(Time));
        vec3 tintColor = mix(palette, warn, smoothstep(0.05, 0.80, warm));
        float sheen = lightBand(Center.x + p.x, Time, 1750.0, 1500.0, 12.0, 105.0);
        ringRgb = mix(ringRgb, tintColor, 0.85 * flow);
        markRgb = mix(markRgb, mix(vec3(1.0), tintColor, 0.45), 0.85 * flow);
        markRgb = mix(markRgb, vec3(1.0), sheen * 0.90 * flow);
    }
    if (warm > 0.001) {
        float beatCycle = fract(Time * 0.8);
        float sweepPhase = clamp((beatCycle - 0.50) / 0.45, 0.0, 1.0);
        float sweepHead = mix(-160.0, 960.0, sweepPhase);
        float sweepWindow = smoothstep(0.50, 0.55, beatCycle) * (1.0 - smoothstep(0.91, 0.95, beatCycle));
        float sweep = (1.0 - smoothstep(14.0, 140.0, abs((Center.x + p.x) - sweepHead))) * sweepWindow;
        float hot = clamp(sweep * 0.60 + warningBeat(Time) * 0.80, 0.0, 1.0) * smoothstep(0.05, 0.60, warm);
        ringRgb = mix(ringRgb, vec3(1.0), hot);
        markRgb = mix(markRgb, vec3(1.0), hot);
        float redWeight = 0.85 * warm * (1.0 - hot);
        ringRgb = mix(ringRgb, WARN_RED, redWeight);
        markRgb = mix(markRgb, WARN_RED, redWeight);
    }
    if (OverGlitch > 0.001) {
        float slice = floor(p.y / 3.0);
        float h = hash21(vec2(slice, floor(Time * 26.0)));
        if (h > 1.0 - 0.32 * clamp(OverGlitch, 0.0, 1.0)) {
            discard;
        }
    }

    vec3 color = (ringRgb * ringAlpha + markRgb * markAlpha) / max(alpha, 1.0e-4);
    color = grade(color);
    fillRgb = mix(GROUND, grade(fillRgb), sky);
    float strobe = mix(1.0, clamp(HeatAlpha, 0.0, 1.0), clamp(Heat, 0.0, 1.0));
    alpha *= strobe;
    ink *= strobe;
    
    
    float off = clamp(Offline, 0.0, 1.0);
    float offOn = step(0.001, off);
    color = mix(color, vec3(1.0, 0.03, 0.02), offOn);
    alpha = clamp(alpha * mix(1.0, off, offOn), 0.0, 1.0);
    ink *= mix(1.0, off, offOn);
    fillAlpha *= 1.0 - offOn;

    float underAlpha = ink + fillAlpha * (1.0 - ink);
    vec3 underRgb = mix(fillRgb, INK, ink / max(underAlpha, 1.0e-4));
    float total = alpha + underAlpha * (1.0 - alpha);
    fragColor = vec4(mix(underRgb, color, alpha / max(total, 1.0e-4)), total * vFade);
}
