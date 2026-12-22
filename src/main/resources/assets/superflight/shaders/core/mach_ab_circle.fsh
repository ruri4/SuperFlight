#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform AbCircleParams {
    vec4 P0; // xyz=uCamPos, w=uTanHalfFov
    vec4 P1; // xyz=uCamRight, w=uAspect
    vec4 P2; // xyz=uCamUp, w=uRadius
    vec4 P3; // xyz=uCamForward, w=uDraw
    vec4 P4; // xyz=uOrigin, w=uSpin
    vec4 P5; // xyz=uNormal, w=uShake
    vec4 P6; // xyz=uRight, w=uIntensity
    vec4 P7; // xyz=uUp, w=uTime
};

#define uCamPos P0.xyz
#define uTanHalfFov P0.w
#define uCamRight P1.xyz
#define uAspect P1.w
#define uCamUp P2.xyz
#define uRadius P2.w
#define uCamForward P3.xyz
#define uDraw P3.w
#define uOrigin P4.xyz
#define uSpin P4.w
#define uNormal P5.xyz
#define uShake P5.w
#define uRight P6.xyz
#define uIntensity P6.w
#define uUp P7.xyz
#define uTime P7.w

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm2(vec2 p) {
    float total = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 3; i++) {
        total += amp * vnoise(p);
        p = p * 2.03 + vec2(17.0, -9.0);
        amp *= 0.5;
    }
    return total;
}

float segDist(vec2 p, vec2 a, vec2 b) {
    vec2 v = b - a;
    vec2 w = p - a;
    float l = max(dot(v, v), 1.0e-6);
    float t = clamp(dot(w, v) / l, 0.0, 1.0);
    return length(w - v * t);
}

float ring(float r, float radius, float width) {
    return smoothstep(width, width * 0.2, abs(r - radius));
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 rd = normalize(uCamForward
            + uCamRight * (ndc.x * uTanHalfFov * uAspect)
            + uCamUp * (ndc.y * uTanHalfFov));
    vec3 normal = normalize(uNormal);
    float denom = dot(rd, normal);
    if (abs(denom) < 1.0e-4) {
        discard;
    }
    float t = dot(uOrigin - uCamPos, normal) / denom;
    if (t <= 0.0) {
        discard;
    }
    vec3 d = uCamPos + rd * t - uOrigin;
    vec2 q = vec2(dot(d, uRight), dot(d, uUp)) / uRadius;
    // shiver with the throttle: the harder the push, the more the circle shakes
    float shT = uTime * 43.0;
    vec2 wob = vec2(sin(shT) + 0.55 * sin(shT * 2.31 + 1.7),
                    cos(shT * 1.27 + 0.9) + 0.55 * sin(shT * 3.07 + 2.3));
    q += wob * uShake;
    float r = length(q);
    if (r > 1.35) {
        discard;
    }

    float ang = atan(q.y, q.x) + uSpin;
    float a01 = fract(ang / 6.2831853);
    float head = uDraw * 1.18;
    float sweep = smoothstep(head, head - 0.14, a01);
    float appear = smoothstep(0.0, 0.08, uDraw);

    float light = 0.0;
    light += 1.00 * ring(r, 0.970, 0.010) * sweep;
    light += 0.55 * ring(r, 0.905, 0.005) * sweep;
    light += 0.40 * ring(r, 0.620, 0.004);
    light += 0.42 * ring(r, 0.300, 0.004);

    float band = step(0.90, r) * step(r, 0.97);
    float tick = abs(fract(a01 * 48.0 + 0.5) - 0.5);
    light += band * smoothstep(0.16, 0.03, tick) * 0.85 * sweep;

    float glyph = 0.0;
    for (int i = 0; i < 12; i++) {
        float base = 6.2831853 * float(i) / 12.0;
        for (int k = 0; k < 3; k++) {
            float aa = base + (float(k) - 1.0) * 0.11;
            vec2 a = 0.72 * vec2(cos(aa), sin(aa));
            float h = (k == 1) ? 0.05 : 0.035;
            vec2 b = a + h * vec2(cos(base + 1.5708), sin(base + 1.5708));
            glyph += smoothstep(0.004, 0.0, segDist(q, a, b));
        }
    }
    light += glyph * 0.60 * sweep;

    for (int f = 0; f < 2; f++) {
        float flip = (f == 0) ? 0.0 : 1.0471976;
        vec2 p0 = 0.52 * vec2(cos(flip), sin(flip));
        vec2 p1 = 0.52 * vec2(cos(flip + 2.0943951), sin(flip + 2.0943951));
        vec2 p2 = 0.52 * vec2(cos(flip + 4.1887902), sin(flip + 4.1887902));
        light += 0.50 * smoothstep(0.004, 0.0, segDist(q, p0, p1)) * sweep;
        light += 0.50 * smoothstep(0.004, 0.0, segDist(q, p1, p2)) * sweep;
        light += 0.50 * smoothstep(0.004, 0.0, segDist(q, p2, p0)) * sweep;
    }

    light += 1.20 * smoothstep(0.055, 0.020, r) * appear;
    light += 0.50 * exp(-pow(r / 0.10, 2.0)) * appear;
    light += 0.10 * exp(-pow((r - 0.97) / 0.06, 2.0)) * sweep;

    float nz = fbm2(vec2(ang * 1.3 + uTime * 0.20, r * 3.0 - uTime * 0.35));
    light += 0.12 * smoothstep(0.55, 0.78, nz)
            * smoothstep(0.20, 0.60, r) * (1.0 - smoothstep(0.75, 0.95, r));

    float alpha = light * uIntensity;
    vec3 colour = mix(vec3(0.55, 0.85, 1.0), vec3(1.0),
            clamp(light, 0.0, 1.0));
    fragColor = vec4(colour * alpha, 1.0);
}
