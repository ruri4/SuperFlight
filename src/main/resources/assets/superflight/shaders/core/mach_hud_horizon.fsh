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

// Lengths are in HUD stage units, angles in radians.
#define Unit (P0.z)
#define Focal (P0.w)
#define Color (P1.rgb)
#define CompassAlpha (P1.w)
#define CosRoll (P2.x)
#define SinRoll (P2.y)
#define Pitch (P2.z)
#define Heading (P2.w)
#define HorizonAlpha (P3.x)
#define LadderAlpha (P3.y)
#define ArrowAlpha (P3.z)
#define Offline (P3.w)
#define KeepRadii (P8)
#define Marker (P9.xy)
#define LineScale (P9.z)
#define OutlineScale (P9.w)

layout(location = 0) in vec2 local;
layout(location = 1) in float vFade;
layout(location = 0) out vec4 fragColor;

const vec3 INK = vec3(0.031, 0.071, 0.118);
const float INK_ALPHA = 0.72;
const float INK_GROW = 0.45;
const float LINE_HALF = 0.35;
const float RUNG_START = 44.0;
const float RUNG_END = 72.0;
const float RUNG_TIP = 4.0;
const float COMPASS_STEP = radians(15.0);

float pixel;

float below(float value, float edge) {
    return 1.0 - smoothstep(edge - pixel * 0.5, edge + pixel * 0.5, value);
}

float between(float value, float low, float high) {
    return below(value, high) * (1.0 - below(value, low));
}

// x collects the line coverage, y the dark edge around it.
void stroke(inout vec2 marks, float across, float halfWidth, float alpha) {
    halfWidth *= LineScale;
    marks.x = max(marks.x, below(across, halfWidth) * alpha);
    marks.y = max(marks.y, below(across, halfWidth + INK_GROW * OutlineScale) * alpha);
}

void drawHorizon(inout vec2 marks, vec2 q, float horizonY) {
    stroke(marks, abs(q.y - horizonY), LINE_HALF, HorizonAlpha);

    float cosPitch = max(cos(Pitch), 1.0e-3);
    float index = round((Heading + atan(q.x * cosPitch, Focal)) / COMPASS_STEP);
    float tickX = Focal * tan(index * COMPASS_STEP - Heading) / cosPitch;
    float height = mod(index + 0.5, 3.0) < 1.0 ? 5.0 : 3.0;
    stroke(marks, abs(q.x - tickX), LINE_HALF, between(q.y, horizonY - height, horizonY) * CompassAlpha);
}

void drawLadder(inout vec2 marks, vec2 q) {
    float rung = round(degrees(Pitch - atan(q.y, Focal)) / 10.0);
    if (LadderAlpha < 0.002 || abs(rung) < 0.5 || abs(rung) > 8.5) {
        return;
    }

    float delta = radians(rung * 10.0) - Pitch;
    float rungY = -Focal * tan(delta);
    float alpha = LadderAlpha * (1.0 - smoothstep(8.0, 17.0, abs(degrees(delta))));
    float x = abs(q.x);
    float dash = rung < 0.0 ? step(fract((x - RUNG_START) / 8.5), 5.0 / 8.5) : 1.0;
    stroke(marks, abs(q.y - rungY), LINE_HALF, between(x, RUNG_START, RUNG_END) * dash * alpha);
    stroke(marks, abs(x - RUNG_END), LINE_HALF, between((q.y - rungY) * sign(rung), 0.0, RUNG_TIP) * alpha);
}

void drawArrow(inout vec2 marks, vec2 q) {
    vec2 tip = vec2(0.0, 67.0);
    vec2 arm = vec2(10.0, -7.0);
    vec2 offset = vec2(abs(q.x), q.y * sign(ArrowAlpha)) - tip;
    float along = clamp(dot(offset, arm) / dot(arm, arm), 0.0, 1.0);
    stroke(marks, length(offset - arm * along), 0.55, abs(ArrowAlpha));
}

float keepOut(vec2 p, vec4 area, float radius) {
    vec2 edge = abs(p - area.xy) - area.zw + radius;
    float outside = length(max(edge, 0.0)) + min(max(edge.x, edge.y), 0.0) - radius;
    return smoothstep(-2.0, 10.0, outside);
}

void main() {
    vec2 p = local / Unit;
    pixel = max(fwidth(p.x), 1.0e-4);
    vec2 q = vec2(p.x * CosRoll - p.y * SinRoll, p.x * SinRoll + p.y * CosRoll);

    vec2 marks = vec2(0.0);
    drawHorizon(marks, q, Focal * tan(Pitch));
    drawLadder(marks, q);
    if (abs(ArrowAlpha) > 0.002) {
        drawArrow(marks, q);
    }

    marks *= 1.0 - clamp((abs(q.x) - 145.0) / 185.0, 0.0, 1.0);
    marks *= keepOut(p, P4, KeepRadii.x) * keepOut(p, P5, KeepRadii.y);
    marks *= keepOut(p, P6, KeepRadii.z) * keepOut(p, P7, KeepRadii.w);
    // The flight marker is wider than it is tall.
    marks *= smoothstep(11.0, 20.0, length((p - Marker) * vec2(1.0, 1.6)));

    float ink = marks.y * INK_ALPHA * step(0.001, OutlineScale);
    float alpha = marks.x + ink * (1.0 - marks.x);
    if (alpha < 0.002) {
        discard;
    }

    float off = clamp(Offline, 0.0, 1.0);
    float offOn = step(0.001, off);
    vec3 line = mix(Color, vec3(1.0, 0.03, 0.02), offOn);
    vec3 rgb = mix(INK, line, marks.x / alpha);
    fragColor = vec4(rgb, alpha * mix(1.0, off, offOn) * vFade);
}
