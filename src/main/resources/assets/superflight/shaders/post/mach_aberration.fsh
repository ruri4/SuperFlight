#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform AberrationParams {
    vec4 P0; // x=uAberration, y=uGrain, z=uSeed, w=0
    vec4 P1; // xy=uRes
};

#define uAberration P0.x
#define uGrain P0.y
#define uSeed P0.z
#define uRes P1.xy

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

void main() {
    vec2 dir = texCoord - 0.5;
    float r = length(dir);
    float k = uAberration * (0.22 + r * 1.9) * 0.020;
    vec2 off = dir * k;
    vec3 c;
    c.r = texture(InSampler, texCoord + off).r;
    c.g = texture(InSampler, texCoord).g;
    c.b = texture(InSampler, texCoord - off).b;
    // Film grain, reseeded once per frame. It rides the aberration pass so the stage 3 look
    // still costs a single full screen draw instead of two.
    if (uGrain > 0.0) {
        float n = hash12(texCoord * uRes + uSeed) - 0.5;
        c += n * uGrain;
    }
    fragColor = vec4(c, 1.0);
}
