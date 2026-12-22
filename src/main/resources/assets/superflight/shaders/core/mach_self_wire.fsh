#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform SelfWireParams {
    mat4 uProj;
    vec4 Params; // x = uProgress, y = uTime
};

layout(location = 0) in float vHeight;
layout(location = 0) out vec4 fragColor;

void main() {
    float uProgress = Params.x;
    float uTime = Params.y;
    float front = clamp(vHeight, 0.0, 1.0);
    float lit = smoothstep(front - 0.25, front + 0.05, uProgress * 1.45);
    float pulse = 0.75 + 0.25 * sin(uTime * 9.0 + vHeight * 4.0);
    float appear = smoothstep(0.0, 0.15, uProgress);
    float fade = 1.0 - smoothstep(0.72, 0.98, uProgress);
    vec3 wire = vec3(0.35, 0.75, 1.0);
    fragColor = vec4(wire * lit * pulse * appear * fade * (1.4 + 1.6 * uProgress), 1.0);
}
