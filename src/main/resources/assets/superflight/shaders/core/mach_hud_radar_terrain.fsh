#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform HudParams {
    vec4 P0;
    vec4 P1;
    vec4 P2;
    vec4 P3;
};

layout(location = 0) in vec2 local;
layout(location = 1) in vec4 vData;
layout(location = 0) out vec4 fragColor;

float sanitize(float v) {
    return (v == v) ? clamp(v, 0.0, 1.0) : 0.0;
}

void main() {
    float r = length(local);
    float edge = max(P0.z - 1.5, 1.0);
    float aa = max(fwidth(r), 0.75);
    float mask = sanitize(1.0 - smoothstep(edge - aa, edge + aa, r));
    if (mask < 0.002) {
        discard;
    }

    float valid = clamp(vData.g, 0.0, 1.0);
    if (valid < 0.02) {
        discard;
    }

    float hNorm = clamp(vData.r / max(valid, 0.001), 0.0, 1.0);
    float water = clamp(vData.b / max(valid, 0.001), 0.0, 1.0);
    float heightY = P3.x + hNorm * max(P3.y, 1.0);
    float deltaY = heightY - P0.w;

    float stepY = max(P2.x, 4.0);
    float cPhase = fract(heightY / stepY);
    float cDist = min(cPhase, 1.0 - cPhase);
    float cWidth = max(fwidth(heightY / stepY) * 1.15, 0.035);
    float contour = sanitize(1.0 - smoothstep(cWidth * 0.5, cWidth * 1.6, cDist));

    vec3 themeCol = P1.rgb;
    float elevTone = clamp((heightY - 40.0) / 160.0, 0.0, 1.0);
    vec3 baseTopo = mix(themeCol * 0.16, themeCol * 0.42, elevTone) + themeCol * contour * 0.28;

    float caution = smoothstep(-12.0, 4.0, deltaY);
    vec3 cautionCol = vec3(1.0, 0.72, 0.18);
    vec3 col = mix(baseTopo, cautionCol * (1.0 + contour * 0.35), caution * 0.85);

    float collide = smoothstep(4.0, 12.0, deltaY);
    vec3 collideCol = vec3(1.0, 0.22, 0.14) + vec3(0.35, 0.12, 0.08) * contour;
    col = mix(col, collideCol, collide);

    float waterMix = smoothstep(0.35, 0.65, water);
    vec3 waterCol = mix(vec3(0.06, 0.20, 0.30), vec3(0.10, 0.28, 0.38), contour * 0.45);
    col = mix(col, waterCol, waterMix);

    float terrainAlpha = mix(0.36, 0.72, smoothstep(-16.0, 12.0, deltaY));
    float alpha = sanitize(terrainAlpha * valid * mask * P1.a);
    if (alpha < 0.002) {
        discard;
    }

    col = clamp(col, 0.0, 1.0);
    float off = clamp(P2.y, 0.0, 1.0);
    float offOn = step(0.001, off);
    col = mix(col, vec3(1.0, 0.03, 0.02), offOn);
    alpha *= mix(1.0, off, offOn);
    fragColor = vec4(col, alpha);
}
