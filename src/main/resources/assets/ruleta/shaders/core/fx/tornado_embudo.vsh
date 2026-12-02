#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    mat4 ModelViewMat;
    mat4 ProjMat;
    float Tiempo;
    vec3 Niebla;
    vec4 Capa;
    vec4 Base;
    vec4 Datos;
};

// Código generado por Claude (Anthropic).
// El embudo del tornado es un volumen de nube que se calcula por píxel (ver el .fsh). Aquí solo se dibuja un cilindro que lo
// envuelve; los vértices llegan ya relativos a la cámara (Position = dónde está ese punto respecto a la cámara).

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
#ifdef FX_ATTR_COLOR
layout(location = FX_ATTR_COLOR) in vec4 Color;
#else
const vec4 Color = vec4(1.0);
#endif


layout(location = 0) out vec3 wp;
layout(location = 1) out float dist;

void main() {
    vec4 v = ModelViewMat * vec4(Position, 1.0);
    dist = length(v.xyz);
    wp = Position;
    gl_Position = ProjMat * v;
}

