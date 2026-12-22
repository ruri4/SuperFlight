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
    vec4 P9;
};

#define Center (P0.xy)
#define HalfSize (P0.zw)
#define ColorA (P1)
#define ColorB (P2)
#define TrackColor (P3)
#define TickColor (P4)
#define DiscColorA (P5)
#define DiscColorB (P6)
#define DiscStroke (P7)
#define Radius (P8.x)
#define Thickness (P8.y)
#define Fill (P8.z)
#define Ticks (P8.w)
#define TickWidth (P9.x)
#define DiscRadius (P9.y)
#define DiscStrokeWidth (P9.z)
#define Time (P9.w)

layout(location = 0) in vec2 local;
layout(location = 0) out vec4 fragColor;











const float TAU = 6.28318530718;
const float RAD_TO_DEG = 57.295779513;
const float PI = 3.14159265359;

void main() {
    vec2 p = local;
    float r = length(p);
    float aa = max(fwidth(r), 0.6);
    float edgeAA = max(aa, 0.75);

    float alpha = 0.0;
    vec3 color = vec3(0.0);

    
    float turn = fract(atan(p.x, -p.y) / TAU);
    float angularAA = edgeAA / max(Radius, 1.0) / TAU;

    float band = 0.0;
    if (Thickness > 0.01) {
        band = 1.0 - smoothstep(Thickness * 0.5 - edgeAA, Thickness * 0.5 + edgeAA, abs(r - Radius));
    }

    if (band > 0.002) {
        float fill = clamp(Fill, 0.0, 1.0);
        float arc = 0.0;
        if (fill > 0.999) {
            arc = 1.0;
        } else if (fill > 0.001) {
            arc = 1.0 - smoothstep(fill - angularAA, fill + angularAA, turn);
        }
        float track = 1.0 - arc;

        float arcAlpha = arc * band * ColorA.a;
        vec3 gradient = mix(ColorA.rgb, ColorB.rgb, clamp(turn / max(fill, 0.001), 0.0, 1.0));

        float trackAlpha = track * band * TrackColor.a;

        float tickAlpha = 0.0;
        vec3 tickRGB = TickColor.rgb;
        if (Ticks > 0.5 && TickColor.a > 0.001) {
            float step = 1.0 / Ticks;
            float cell = fract(turn / step + 0.5);
            float degrees = abs(cell - 0.5) * step * 360.0;
            float halfWidth = max(TickWidth, 0.15) * 0.5;
            float angularEdge = max(angularAA * 360.0, 1.0e-4);
            float tick = 1.0 - smoothstep(halfWidth - angularEdge, halfWidth + angularEdge, degrees);
            tickAlpha = tick * band * TickColor.a;
        }

        color += gradient * arcAlpha;
        color += TrackColor.rgb * trackAlpha;
        color += tickRGB * tickAlpha;
        alpha += arcAlpha + trackAlpha + tickAlpha;
    }

    if (DiscRadius > 0.5) {
        float cover = 1.0 - smoothstep(DiscRadius - edgeAA, DiscRadius + edgeAA, r);
        float t = clamp(r / max(DiscRadius, 1.0), 0.0, 1.0);
        vec3 discRGB = mix(DiscColorA.rgb, DiscColorB.rgb, t * t);
        
        discRGB *= 1.0 - 0.06 * smoothstep(DiscRadius - 12.0, DiscRadius - 1.0, r);
        float discAlpha = cover * DiscColorA.a;
        float strokeWidth = max(DiscStrokeWidth, 0.6);
        float stroke = 1.0 - smoothstep(strokeWidth * 0.5 - edgeAA, strokeWidth * 0.5 + edgeAA,
                abs(r - (DiscRadius - strokeWidth * 0.5)));
        float strokeAlpha = stroke * DiscStroke.a;
        color += discRGB * discAlpha;
        color += DiscStroke.rgb * strokeAlpha;
        alpha += discAlpha + strokeAlpha;
    }

    if (alpha < 0.002) {
        discard;
    }
    fragColor = vec4(color / max(alpha, 1.0e-4), clamp(alpha, 0.0, 1.0));
}
