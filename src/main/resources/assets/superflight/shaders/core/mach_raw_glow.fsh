#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform RawGlowParams {
    vec4 P0; // xy = uResolution, z = uTime, w = uIntensity
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 centred = texCoord - 0.5;
    centred.x *= P0.x / max(P0.y, 1.0);

    float dist = length(centred);
    float core = smoothstep(0.20, 0.0, dist);
    float halo = smoothstep(0.42, 0.05, dist) * 0.45;
    float pulse = 0.75 + 0.25 * sin(P0.z * 5.0);

    vec3 heat = mix(vec3(1.0, 0.28, 0.05), vec3(1.0, 0.90, 0.70), core);
    float glow = (core + halo) * pulse * P0.w;

    fragColor = vec4(heat * glow, 1.0);
}
