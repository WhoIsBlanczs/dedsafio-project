#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    mat4 ModelViewMat;
    mat4 ProjMat;
    float Tiempo;
    float Cubre;
    vec4 Forma;
    vec4 Grieta;
    vec4 GrietaForma;
};

// Código generado por Claude (Anthropic).
// El cielo del Momento Reviil se dibuja en un cubo centrado en la cámara: la posición de cada vértice es también
// la dirección en la que se mira, y se la pasa al fragment shader para que calcule el cielo en esa dirección.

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

