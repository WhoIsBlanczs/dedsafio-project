#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    mat4 ModelViewMat;
    mat4 ProjMat;
    float Tiempo;
    vec3 SolDir;
    vec3 Lado;
    vec3 Cielo;
    vec3 Horizonte;
    vec4 Fase;
    vec2 Brillo;
};

// Código generado por Claude (Anthropic).
// El cielo del eclipse se dibuja en un cubo centrado en la cámara: cada vértice es también la dirección en la que se mira.

#ifdef FX_ATTR_POSITION
layout(location = FX_ATTR_POSITION) in vec3 Position;
#else
const vec3 Position = vec3(0.0);
#endif


layout(location = 0) out vec3 direccion;

void main() {
    direccion = Position;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}

