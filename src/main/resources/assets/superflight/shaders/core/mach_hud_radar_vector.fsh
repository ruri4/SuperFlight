#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform HudParams {
    vec4 P0;
    vec4 P1;
};

layout(location = 0) in vec2 local;
layout(location = 1) in vec4 vColor;
layout(location = 0) out vec4 fragColor;

float sanitize(float v) {
    return (v == v) ? clamp(v, 0.0, 1.0) : 0.0;
}

void main() {
    float clipMask = 1.0;
    if (P0.z > 0.0) {
        float r = length(local);
        clipMask = sanitize(1.0 - smoothstep(P0.z - 0.75, P0.z + 0.75, r));
    }

    float alpha = sanitize(vColor.a * clipMask * P1.x);
    if (alpha < 0.002) {
        discard;
    }

    vec3 color = clamp(vColor.rgb, 0.0, 1.0);
    float off = clamp(P0.w, 0.0, 1.0);
    float offOn = step(0.001, off);
    color = mix(color, vec3(1.0, 0.03, 0.02), offOn);
    alpha *= mix(1.0, off, offOn);
    fragColor = vec4(color, alpha);
}
