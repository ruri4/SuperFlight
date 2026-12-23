#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(std140) uniform HudParams {
    vec4 P0;
    vec4 P1;
    vec4 P2;
    vec4 P3;
    vec4 P4;
    vec4 P5;
    vec4 P6;
    vec4 P7;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 uv;
layout(location = 1) out vec2 pos;
layout(location = 2) out float vFade;

void main() {
    vec2 offset = Position.xy + P1.xy;
    uv = UV0;
    pos = Position.xy;
    vFade = Color.a;
    gl_Position = ProjMat * ModelViewMat * vec4(offset, Position.z, 1.0);
}
