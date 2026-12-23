#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D uDepthTex;

layout(std140) uniform PackGlowParams {
    mat4 uProj;
    mat4 uView;
    vec4 G0; // xy=uScreen, z=float(uUseDepth), w=0
};

layout(location = 0) in vec4 vColor;

layout(location = 0) out vec4 fragColor;

// Distance in blocks along the view direction for a depth buffer value.
float viewDistance(float depth) {
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 2.0 - 1.0;
    #endif
    float denom = depth + uProj[2][2];
    return abs(denom) > 1.0e-7 ? uProj[3][2] / denom : 0.0;
}

void main() {
    if (G0.z > 0.5) {
        float scene = texture(uDepthTex, gl_FragCoord.xy / G0.xy).r;
        float sceneDistance = scene > 0.00001 ? viewDistance(scene) : 0.0;
        // The small margin keeps lines on the surface they outline.
        if (sceneDistance > 0.0 && viewDistance(gl_FragCoord.z) > sceneDistance + 0.02) {
            discard;
        }
    }

    fragColor = vec4(vColor.rgb * vColor.a, 1.0);
}
