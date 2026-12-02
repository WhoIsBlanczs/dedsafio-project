#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    mat4 ModelViewMat;
    mat4 ProjMat;
    float Modo;
    float Tiempo;
    float Semilla;
    vec4 HongoA;
    vec4 HongoB;
    vec4 HongoC;
};

// Código generado por Claude (Anthropic). Misiles de los Phora: posición, color (o normal) y textura.

#ifdef FX_ATTR_POSITION
layout(location = FX_ATTR_POSITION) in vec3 Position;
#else
const vec3 Position = vec3(0.0);
#endif
#ifdef FX_ATTR_COLOR
layout(location = FX_ATTR_COLOR) in vec4 Color;
#else
const vec4 Color = vec4(1.0);
#endif
#ifdef FX_ATTR_UV0
layout(location = FX_ATTR_UV0) in vec2 UV0;
#else
const vec2 UV0 = vec2(0.0);
#endif


layout(location = 0) out vec4 vColor;
layout(location = 1) out vec2 vUV;
layout(location = 2) out vec3 vPos;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vColor = Color;
    vUV = UV0;
    vPos = Position;
}

