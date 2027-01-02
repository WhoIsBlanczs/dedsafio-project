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
in vec3 Normal;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec3 localDir;
out vec3 viewNormal;
out vec3 viewDir;
out vec2 meteorMeta;
out vec4 colorData;

void main() {
    vec3 dir = normalize(Normal);
    float time = GameTime * 1200.0;
    float reentry = clamp(UV0.x, -1.0, 1.0);
    float seed = UV0.y * 1000.0;

    // Subtle thermal throb along surface normal, stronger on the superheated leading face.
    float pulse = sin(time * 9.0 + dir.x * 7.0 + dir.y * 9.0 + seed) * 0.03 * (0.35 + 0.65 * max(0.0, reentry));
    vec3 displaced = Position + dir * pulse;

    vec4 viewPos = ModelViewMat * vec4(displaced, 1.0);
    gl_Position = ProjMat * viewPos;

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    localDir = dir;
    viewNormal = normalize((ModelViewMat * vec4(dir, 0.0)).xyz);
    viewDir = normalize(-viewPos.xyz);
    meteorMeta = UV0;
    colorData = Color;
}
