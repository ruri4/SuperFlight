#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform ShockwaveParams {
    vec4 CamPosCount;      // xyz = uCamPos, w = float(uCount)
    vec4 CamRightTan;      // xyz = uCamRight, w = uTanHalfFov
    vec4 CamUpAspect;      // xyz = uCamUp, w = uAspect
    vec4 CamForwardPad;    // xyz = uCamForward
    vec4 OriginRadius[16]; // xyz = uOrigin[i], w = uRadius[i]
    vec4 AxisAlpha[16];    // xyz = uAxis[i], w = uAlpha[i]
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 rayDir = normalize(CamForwardPad.xyz
            + CamRightTan.xyz * (ndc.x * CamRightTan.w * CamUpAspect.w)
            + CamUpAspect.xyz * (ndc.y * CamRightTan.w));

    int count = int(CamPosCount.w + 0.5);
    vec3 camPos = CamPosCount.xyz;
    vec3 accum = vec3(0.0);

    for (int i = 0; i < 16; i++) {
        if (i >= count) break;

        vec3 origin = OriginRadius[i].xyz;
        float radius = OriginRadius[i].w;
        vec3 normal = AxisAlpha[i].xyz;
        float alpha = AxisAlpha[i].w;

        float denom = dot(rayDir, normal);
        if (abs(denom) < 1e-4) continue;

        float t = dot(origin - camPos, normal) / denom;
        if (t <= 0.0) continue;

        vec3 hit = camPos + rayDir * t;
        float dist = length(hit - origin);
        float edge = abs(dist - radius);

        float aa = max(fwidth(dist) * 1.2, 0.01);
        float coreWidth = max(radius * 0.016, 0.045);
        float core = 1.0 - smoothstep(coreWidth, coreWidth + aa * 2.0, edge);
        float halo = exp(-edge / (coreWidth * 7.0)) * 0.20;

        float intensity = (core + halo) * alpha;
        if (intensity <= 0.002) continue;

        vec3 colour = mix(vec3(0.62, 0.78, 1.0), vec3(1.0, 1.0, 0.98), core);
        accum += colour * intensity;
    }

    fragColor = vec4(accum, 1.0);
}
