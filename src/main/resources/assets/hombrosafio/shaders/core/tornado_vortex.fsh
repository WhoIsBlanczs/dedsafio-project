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



in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

#ifndef OIT_ALPHA_ONLY
out vec4 fragColor;
#endif

float hash2(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

float noise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash2(i), hash2(i + vec2(1.0, 0.0)), f.x),
        mix(hash2(i + vec2(0.0, 1.0)), hash2(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

float fbm2(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 2; i++) {
        v += a * noise2(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p;
        a *= 0.5;
    }
    return v / 0.75;
}

void main() {
    float time = GameTime * 1200.0;
    float mode = vertexColor.r;
    float intensity = vertexColor.g;
    float seed = vertexColor.b * 43.0;
    float globalAlpha = vertexColor.a;

    float ang = texCoord0.x * 6.28318530718;
    float h = clamp(texCoord0.y, 0.0, 1.0);

    vec3 rgb = vec3(0.15);
    float alpha = 0.0;

    if (mode < 0.30) {
        // Mode 0: Dark dense inner storm vortex with crimson ReviiL storm glow & lightning flashes.
        float twist = ang * 2.0 + h * 11.0 - time * 6.8 + seed;
        float wisp = fbm2(vec2(cos(twist), sin(twist)) * 2.1 + vec2(seed, h * 4.6 - time * 1.9));
        float rib = 0.5 + 0.5 * sin(ang * 3.0 + h * 14.0 - time * 8.6 + wisp * 3.4);

        vec3 darkCore = vec3(0.08, 0.09, 0.11);
        vec3 stormCloud = vec3(0.24, 0.26, 0.30);
        vec3 revilGlow = vec3(0.86, 0.16, 0.07);

        rgb = mix(darkCore, stormCloud, smoothstep(0.22, 0.85, wisp * 0.7 + rib * 0.3));
        float crimsonRim = (1.0 - smoothstep(0.0, 0.34, h)) * 0.55 + smoothstep(0.72, 1.0, h) * 0.35;
        rgb = mix(rgb, revilGlow, clamp(crimsonRim * rib, 0.0, 0.58));

        float flashWave = pow(max(0.0, sin(time * 3.1 + seed * 2.0)), 14.0);
        float boltMask = smoothstep(0.76, 0.96, rib * wisp) * smoothstep(0.20, 0.85, h);
        rgb += vec3(1.0, 0.42, 0.28) * boltMask * flashWave * 1.1;

        float endFade = smoothstep(0.0, 0.03, h) * (1.0 - smoothstep(0.90, 1.0, h));
        alpha = (0.76 + 0.22 * wisp) * endFade;
    } else if (mode < 0.60) {
        // Mode 1: Outer translucent billowing wind shroud.
        float twist = ang * 2.0 + h * 8.5 - time * 5.2 + seed * 0.7;
        float wisp = fbm2(vec2(cos(twist), sin(twist)) * 2.4 + vec2(0.0, h * 3.8 - time * 1.5));
        float streak = 0.5 + 0.5 * sin(ang * 4.0 + h * 16.0 - time * 7.2 + wisp * 2.6);

        vec3 windAsh = vec3(0.45, 0.47, 0.51);
        vec3 dustTint = vec3(0.40, 0.33, 0.28);
        vec3 collarTint = vec3(0.62, 0.18, 0.12);
        rgb = mix(dustTint, windAsh, smoothstep(0.05, 0.42, h));
        rgb = mix(rgb, collarTint, smoothstep(0.74, 0.98, h) * 0.42);
        rgb += vec3(0.12) * streak * wisp;

        float body = smoothstep(0.18, 0.86, wisp * 0.65 + streak * 0.35);
        float endFade = smoothstep(0.0, 0.05, h) * (1.0 - smoothstep(0.84, 1.0, h));
        alpha = (0.14 + 0.40 * body) * endFade;
    } else if (mode < 0.85) {
        // Mode 2: Swirling ground debris & dust skirt around base.
        float twist = ang * 3.0 + h * 6.0 - time * 9.0 + seed;
        float dust = fbm2(vec2(cos(twist), sin(twist)) * 2.8 + vec2(seed, h * 3.0 - time * 2.2));
        vec3 soil = vec3(0.32, 0.27, 0.23);
        vec3 ash = vec3(0.52, 0.44, 0.38);
        rgb = mix(soil, ash, dust);
        rgb = mix(rgb, vec3(0.70, 0.22, 0.12), (1.0 - h) * dust * 0.28);

        float edge = smoothstep(0.0, 0.36, h) * (1.0 - smoothstep(0.65, 1.0, h));
        alpha = (0.28 + 0.52 * dust) * edge;
    } else {
        // Mode 3: Orbiting jagged debris silhouettes inside the vortex.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float a = atan(p.y, p.x);
        float r = length(p) + 0.20 * sin(a * 4.0 + seed) + 0.12 * cos(a * 3.0 - seed * 1.7);
        float shape = 1.0 - smoothstep(0.52, 0.78, r);
        rgb = mix(vec3(0.11, 0.10, 0.09), vec3(0.32, 0.21, 0.17), 0.5 + 0.5 * p.y);
        alpha = shape * 0.92;
    }

    alpha = clamp(alpha * globalAlpha * (0.25 + 0.75 * intensity), 0.0, 1.0);
    vec4 color = vec4(rgb, alpha) * ColorModulator;
    if (color.a <= 0.004) {
        discard;
    }

    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
    #else
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    vec4 fogColor = vec4(FogColor.rgb * color.a, FogColor.a);
    #else
    vec4 fogColor = FogColor;
    #endif
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, fogColor);
    #endif
}
