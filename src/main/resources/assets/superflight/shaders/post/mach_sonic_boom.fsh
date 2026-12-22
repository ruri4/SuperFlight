#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SonicBoomParams {
    vec4 P0; // Throttle, RippleTime, Time, TakeoffShake
    vec4 P1; // ShakeScale, 0, 0, 0
};

#define Throttle (P0.x)
#define RippleTime (P0.y)
#define Time (P0.z)
#define TakeoffShake (P0.w)
#define ShakeScale (P1.x)

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;














void main() {
    vec2 uv = texCoord;
    vec2 centre = vec2(0.5, 0.5);

    float throttle = clamp(Throttle, 0.0, 1.0);

    
    
    float shake = 0.0;
    
    
    float speedScale = ShakeScale > 0.001 ? clamp(ShakeScale, 0.0, 2.0) : 1.0;
    if (throttle > 0.6) {
        shake = (throttle - 0.6) * 0.0032 * speedScale;
    }
    
    if (throttle > 0.0 && throttle < 0.18) {
        shake += (0.18 - throttle) * 0.0045 * speedScale;
    }
    if (TakeoffShake > 0.0) {
        shake += sin(Time * 137.0) * 0.018 * TakeoffShake;
    }
    uv.x += sin(Time * 61.3) * shake;
    uv.y += cos(Time * 83.7) * shake;

    
    float sonic = max(0.0, (throttle - 0.6) / 0.4);
    float fade = max(0.0, 1.0 - RippleTime);
    float radius = distance(uv, centre);

    if (sonic > 0.0 && radius > 0.002) {
        vec2 dir = normalize(uv - centre);
        
        float offset = 0.0065 * sonic * fade * radius * radius * 4.0;
        float r = texture(InSampler, uv + dir * offset).r;
        float g = texture(InSampler, uv).g;
        float b = texture(InSampler, uv - dir * offset).b;
        fragColor = vec4(r, g, b, 1.0);
    } else {
        fragColor = vec4(texture(InSampler, uv).rgb, 1.0);
    }
}
