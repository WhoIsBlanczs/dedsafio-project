#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    float Fuerza;
    vec4 Neblina;
    vec4 Rango;
    mat4 ModelViewMat;
    mat4 ProjMat;
};
#ifdef FX_ATTR_POSITION
layout(location = FX_ATTR_POSITION) in vec3 Position;
#else
const vec3 Position = vec3(0.0);
#endif
layout(location = 0) out vec2 texCoord;
void main() {
    texCoord = Position.xy * 0.5 + 0.5;
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}
