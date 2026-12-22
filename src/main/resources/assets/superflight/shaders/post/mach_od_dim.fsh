#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform OdDimParams {
    vec4 P0; // x = uAmount, y = uAspect
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    float a = clamp(P0.x, 0.0, 1.0);
    float lum = dot(c, vec3(0.299, 0.587, 0.114));
    vec3 graded = mix(c, vec3(lum), 0.25 * a);
    graded *= mix(vec3(1.0), vec3(0.24, 0.33, 0.66), a);
    vec2 d = (texCoord - 0.5) * vec2(P0.y, 1.0);
    graded *= 1.0 - 0.35 * a * smoothstep(0.25, 0.85, length(d));
    fragColor = vec4(graded, 1.0);
}
