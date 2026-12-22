#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 aPos; // xyz = camera space position, w = height 0..1

layout(std140) uniform SelfWireParams {
    mat4 uProj;
    vec4 Params; // x = uProgress, y = uTime
};

layout(location = 0) out float vHeight;

void main() {
    vHeight = aPos.w;
    if (aPos.z > -0.02) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        return;
    }
    gl_Position = uProj * vec4(aPos.xyz, 1.0);
}
