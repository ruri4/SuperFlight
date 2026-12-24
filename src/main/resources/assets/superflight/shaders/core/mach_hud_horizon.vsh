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
    vec4 P8;
    vec4 P9;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 local;
layout(location = 1) out float vFade;

void main() {
    local = Position.xy - P0.xy;
    vFade = Color.a;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
