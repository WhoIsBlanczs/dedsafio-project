#version 150

uniform float GameTime;
uniform vec2 ScreenSize;

uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
#define FogEnvironmentalStart FogStart
#define FogEnvironmentalEnd FogEnd
#define FogRenderDistanceStart FogStart
#define FogRenderDistanceEnd FogEnd
float fog_spherical_distance(vec3 p) { return length(p); }
float fog_cylindrical_distance(vec3 p) { return max(length(p.xz), abs(p.y)); }
float linear_fog_value(float d, float a, float b) { return d <= a ? 0.0 : (d < b ? smoothstep(a, b, d) : 1.0); }
float total_fog_value(float s, float c, float a, float b, float e, float f) { return max(linear_fog_value(s, a, b), linear_fog_value(c, e, f)); }
vec4 apply_fog(vec4 color, float s, float c, float a, float b, float e, float f, vec4 fogc) { return vec4(mix(color.rgb, fogc.rgb, total_fog_value(s, c, a, b, e, f) * fogc.a), color.a); }

uniform mat4 ModelViewMat;
uniform mat4 TextureMat;
uniform vec4 ColorModulator;
uniform vec3 ModelOffset;

uniform mat4 ProjMat;


in vec3 Position;
in vec2 UV0;
in vec4 Color;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec2 texCoord0;
out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    texCoord0 = UV0;
    vertexColor = Color;
}
