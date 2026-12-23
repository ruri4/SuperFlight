#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform PackGlowParams {
    mat4 uProj;
    mat4 uView;
    vec4 G0; // xy=uScreen, z=float(uUseDepth), w=0
};

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec4 aColor;

layout(location = 0) out vec4 vColor;

void main() {
    vColor = aColor;
    gl_Position = uProj * uView * vec4(aPos, 1.0);
}
