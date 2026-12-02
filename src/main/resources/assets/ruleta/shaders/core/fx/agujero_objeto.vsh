#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    mat4 ModelViewMat;
    mat4 ProjMat;
    mat4 VistaMundo;
    float MezclaCielo;
    vec3 CamRel;
    vec3 QDer;
    vec3 QArr;
    float Tiempo;
    float Escala;
    float Gris;
};
// Código generado por Claude (Anthropic).
// Agujero negro como objeto en el mundo: un cuadrado perpendicular a la visual. Position es relativa a la cámara, así que
// también es la dirección real en la que se mira (para trazar el rayo de cada píxel).
#ifdef FX_ATTR_POSITION
layout(location = FX_ATTR_POSITION) in vec3 Position;
#else
const vec3 Position = vec3(0.0);
#endif
#ifdef FX_ATTR_UV0
layout(location = FX_ATTR_UV0) in vec2 UV0;
#else
const vec2 UV0 = vec2(0.0);
#endif
layout(location = 0) out vec2 uv;
layout(location = 1) out vec3 dir;
void main() {
    uv = UV0 * 2.0 - 1.0;
    dir = mat3(VistaMundo) * Position;   // Position llega en coordenadas de vista (como en la supernova)
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}

