#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform FxParams {
    mat4 ModelViewMat;
    mat4 ProjMat;
};
// position_color de 1.21.1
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
layout(location = 0) out vec4 vertexColor;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
}

