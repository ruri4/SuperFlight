#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform HudParams {
    vec4 P0;
    vec4 P1;
    vec4 P2;
    vec4 P3;
    vec4 P4;
};

#define Center (P0.xy)
#define OutlineScale (P0.w)
#define BaseColor (P1)
#define DotColor (P2)
#define Radius (P3.x)
#define Thickness (P3.y)
#define GapCos (P3.z)
#define WingLength (P3.w)
#define DotRadius (P4.x)
#define Warp (P4.y)
#define Heat (P4.z)
#define HeatAlpha (P4.w)
#define Offline (P0.z)

layout(location = 0) in vec2 local;
layout(location = 1) in float vFade;
layout(location = 0) out vec4 fragColor;

const vec3 INK = vec3(0.031, 0.071, 0.118);
const float INK_ALPHA = 0.72;




void main() {
    float radius = max(Radius, 1.0);
    float halfT = max(Thickness, 0.45) * 0.5;
    vec2 p = local;
    float r = length(p);
    
    
    float aa = max(fwidth(r), 1.0e-4) * 0.55;

    float invR = r > 1.0e-5 ? 1.0 / r : 0.0;
    float dirY = abs(p.y) * invR;

    
    float arcMask = smoothstep(GapCos - 0.05, GapCos + 0.05, dirY);
    float ringBand = 1.0 - smoothstep(halfT - aa, halfT + aa, abs(r - radius));
    float arcs = ringBand * arcMask;

    
    float wingStart = radius - halfT + 0.6;
    float wingEnd = radius + max(WingLength, 0.5);
    float ax = abs(p.x);
    float wing = (1.0 - smoothstep(halfT - aa, halfT + aa, abs(p.y)))
            * smoothstep(wingStart - aa, wingStart + aa, ax)
            * (1.0 - smoothstep(wingEnd - aa, wingEnd + aa, ax));

    
    float dotRadius = max(DotRadius, 0.6);
    float dot0 = 1.0 - smoothstep(dotRadius - aa, dotRadius + aa, r);

    float dotCov = max(wing, dot0);
    float coverage = clamp(max(arcs, dotCov), 0.0, 1.0);

    float grow = halfT * 0.9 * OutlineScale;
    float inkHalf = halfT + grow;
    float arcInk = (1.0 - smoothstep(inkHalf - aa, inkHalf + aa, abs(r - radius))) * arcMask;
    float wingInk = (1.0 - smoothstep(inkHalf - aa, inkHalf + aa, abs(p.y)))
            * smoothstep(wingStart - aa, wingStart + aa, ax)
            * (1.0 - smoothstep(wingEnd + grow - aa, wingEnd + grow + aa, ax));
    float dotInk = 1.0 - smoothstep(dotRadius + grow - aa, dotRadius + grow + aa, r);
    float ink = max(arcInk, max(wingInk, dotInk)) * INK_ALPHA * step(0.001, OutlineScale);
    if (max(coverage, ink) <= 0.002) {
        discard;
    }

    
    
    vec3 colour = (BaseColor.rgb * arcs + DotColor.rgb * dotCov) / max(coverage, 1.0e-4);
    
    float g = dot(colour, vec3(0.299, 0.587, 0.114));
    colour = mix(colour, vec3(g), clamp(Warp, 0.0, 1.0));
    
    colour = mix(colour, vec3(1.0, 0.55, 0.06), clamp(Heat, 0.0, 1.0));
    float strobe = mix(1.0, clamp(HeatAlpha, 0.0, 1.0), clamp(Heat, 0.0, 1.0));
    
    float off = clamp(Offline, 0.0, 1.0);
    float offOn = step(0.001, off);
    colour = mix(colour, vec3(1.0, 0.03, 0.02), offOn);
    float total = coverage + ink * (1.0 - coverage);
    fragColor = vec4(mix(INK, colour, coverage / max(total, 1.0e-4)), BaseColor.a * total * strobe * mix(1.0, off, offOn) * vFade);
}
