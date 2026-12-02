#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    float Tiempo;
    float Cara;
    float Modo;
    mat4 ModelViewMat;
    mat4 ProjMat;
};
// Código generado por Claude (Anthropic).
// Cuadrado a pantalla completa (de -1 a 1) para hornear una cara del cielo.
#ifdef FX_ATTR_POSITION
layout(location = FX_ATTR_POSITION) in vec3 Position;
#else
const vec3 Position = vec3(0.0);
#endif
layout(location = 0) out vec2 pos;
void main() {
    pos = Position.xy;
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}

