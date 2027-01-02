#version 150
#define OIT_ADDITIVE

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
    for (int i = 0; i < 3; i++) {
        v += a * noise2(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p;
        a *= 0.5;
    }
    return v / 0.875;
}

vec4 calculateFinalColor(vec4 color) {
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    #else
    color.rgb *= color.a;
    #endif
    return color;
}

void main() {
    float time = GameTime * 1200.0;
    float mode = vertexColor.r;
    float prog = vertexColor.g;
    float seed = vertexColor.b * 43.0;
    float globalAlpha = vertexColor.a;

    vec3 crimson = vec3(0.85, 0.10, 0.02);
    vec3 orange = vec3(1.0, 0.45, 0.06);
    vec3 hot = vec3(1.0, 0.94, 0.68);

    vec3 rgb = vec3(0.0);
    float alpha = 0.0;

    if (mode < 0.18) {
        // Mode 0: Reentry plasma wake along crossed ribbons (UV.x across 0..1, UV.y head 0 -> tail 1).
        float across = abs(texCoord0.x * 2.0 - 1.0);
        float len = clamp(texCoord0.y, 0.0, 1.0);
        float widthProfile = exp(-across * across * mix(2.2, 5.2, len));
        float turb = fbm2(vec2(texCoord0.x * 3.5 + seed, len * 5.2 - time * 7.2));
        float sparks = smoothstep(0.66, 0.92, noise2(vec2(texCoord0.x * 8.0 - seed, len * 11.0 - time * 10.5)));

        float headFade = smoothstep(0.0, 0.06, len);
        float tailFade = pow(1.0 - len, 1.35);
        float core = exp(-across * across * 9.0) * (1.0 - smoothstep(0.02, 0.34, len));

        float body = widthProfile * (0.45 + 0.85 * turb) * headFade * tailFade;
        alpha = clamp(body * 0.85 + core * 0.95 + sparks * widthProfile * tailFade * 0.55, 0.0, 1.0);

        rgb = mix(crimson, orange, smoothstep(0.15, 0.72, body + turb * 0.25));
        rgb = mix(rgb, hot, clamp(core + sparks * 0.65, 0.0, 1.0));
    } else if (mode < 0.38) {
        // Mode 1a: Bow-shock coma halo around the meteor head.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);
        float swirl = fbm2(vec2(cos(ang) * 2.5 + seed, sin(ang) * 2.5 - time * 5.0));
        float halo = exp(-r * r * 5.0) * (0.7 + 0.3 * swirl) * (1.0 - smoothstep(0.65, 1.0, r));
        rgb = mix(orange, hot, exp(-r * r * 11.0));
        alpha = clamp(halo, 0.0, 1.0);
    } else if (mode < 0.70) {
        // Mode 1b: Ground danger target ring before impact.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);

        float outerBand = 1.0 - smoothstep(0.0, 0.11, abs(r - 0.82));
        float segments = 0.68 + 0.32 * sin(ang * 8.0 - time * 6.0 + seed);
        float innerTarget = mix(0.82, 0.10, prog);
        float pulseBand = 1.0 - smoothstep(0.0, 0.08, abs(r - innerTarget));
        float fill = (1.0 - smoothstep(0.0, 0.84, r)) * (0.10 + 0.28 * prog * prog);
        float edgeMask = 1.0 - smoothstep(0.88, 0.98, r);

        float intensity = (outerBand * segments * (0.65 + 0.45 * prog) + pulseBand * (0.6 + 0.5 * prog) + fill) * edgeMask;
        rgb = mix(crimson, orange, clamp(outerBand + prog * 0.45, 0.0, 1.0));
        rgb = mix(rgb, hot, clamp(pulseBand * prog, 0.0, 1.0));
        alpha = clamp(intensity * (0.55 + 0.45 * prog), 0.0, 1.0);
    } else if (mode < 0.90) {
        // Mode 2a: Expanding ground shockwave ring after impact.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);
        float waveNoise = fbm2(vec2(cos(ang) * 3.0 + seed, sin(ang) * 3.0 + prog * 4.0));

        float front = mix(0.18, 0.88, prog);
        float ring = (1.0 - smoothstep(0.0, 0.15, abs(r - front))) * (0.75 + 0.25 * waveNoise);
        float afterglow = (1.0 - smoothstep(0.0, front + 0.08, r)) * (1.0 - prog) * 0.35;
        float edgeMask = 1.0 - smoothstep(0.86, 0.98, r);

        rgb = mix(orange, hot, clamp(ring * (1.0 - prog * 0.4), 0.0, 1.0));
        alpha = clamp((ring + afterglow) * edgeMask * (1.0 - prog), 0.0, 1.0);
    } else {
        // Mode 2b: Expanding 3D fireball shockwave dome after impact (turbulent plasma streaks, smooth ground fade).
        float n = fbm2(vec2(texCoord0.x * 8.0 + seed, texCoord0.y * 5.0 - prog * 4.5));
        float streaks = noise2(vec2(texCoord0.x * 15.0 - seed, texCoord0.y * 10.0 - prog * 7.0));
        float rawFlame = clamp(n * 0.65 + streaks * 0.45 + (1.0 - prog) * 0.12, 0.0, 1.0);
        float flame = smoothstep(0.36, 0.92, rawFlame);
        float topFade = smoothstep(0.0, 0.14, texCoord0.y);
        float groundFade = 1.0 - smoothstep(0.62, 1.0, texCoord0.y);
        rgb = mix(crimson, orange, flame);
        rgb = mix(rgb, hot, smoothstep(0.74, 0.98, flame) * (1.0 - prog)) * 0.55;
        alpha = clamp(flame * topFade * groundFade * (1.0 - prog) * 0.68, 0.0, 1.0);
    }

    alpha *= globalAlpha;

    float fog = total_fog_value(
        sphericalVertexDistance,
        cylindricalVertexDistance,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd
    );
    vec4 color = vec4(rgb, alpha) * ColorModulator * (1.0 - fog);

    #ifdef OIT_ADDITIVE
    color.a = min(0.99, color.a);
    #endif

    if (color.a <= 0.002) {
        discard;
    }

    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
    #else
    fragColor = calculateFinalColor(color);
    #endif
}
