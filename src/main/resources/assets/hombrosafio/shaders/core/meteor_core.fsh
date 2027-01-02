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
in vec3 localDir;
in vec3 viewNormal;
in vec3 viewDir;
in vec2 meteorMeta;
in vec4 colorData;

out vec4 fragColor;

float hash3(vec3 p) {
    return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453123);
}

float noise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(hash3(i), hash3(i + vec3(1, 0, 0)), f.x),
            mix(hash3(i + vec3(0, 1, 0)), hash3(i + vec3(1, 1, 0)), f.x), f.y),
        mix(mix(hash3(i + vec3(0, 0, 1)), hash3(i + vec3(1, 0, 1)), f.x),
            mix(hash3(i + vec3(0, 1, 1)), hash3(i + vec3(1, 1, 1)), f.x), f.y),
        f.z
    );
}

float fbm3(vec3 p) {
    return (noise3(p) * 0.6667 + noise3(p * 2.07 + vec3(13.1, 7.7, 19.3)) * 0.3333);
}

void main() {
    float time = GameTime * 1200.0;
    float seed = meteorMeta.y * 37.0;
    float reentry = clamp(meteorMeta.x, -1.0, 1.0);
    vec3 dir = normalize(localDir);

    vec3 samplePos = dir * 3.8 + vec3(seed, seed * 0.57, -seed * 0.83);
    float rockNoise = fbm3(samplePos * 1.45);

    // Analytical 3D ridge fissures: sharp cellular-like magma veins without 27-tap Voronoi loops.
    float ridgeA = 1.0 - abs(noise3(samplePos + (rockNoise - 0.5) * 0.55) * 2.0 - 1.0);
    float ridgeB = 1.0 - abs(noise3(samplePos * 2.17 + vec3(9.3, -5.1, 4.7)) * 2.0 - 1.0);
    float crackMask = clamp(max(pow(ridgeA, 5.0), pow(ridgeB, 4.0) * 0.85), 0.0, 1.0);
    float pulse = 0.82 + 0.18 * sin(time * 7.5 + rockNoise * 12.0 + seed);
    float magma = clamp(crackMask * pulse, 0.0, 1.0);

    // Basaltic charred crust with micro-relief shading.
    vec3 crustDark = vec3(0.05, 0.035, 0.035);
    vec3 crustWarm = vec3(0.19, 0.11, 0.085);
    float shade = 0.45 + 0.55 * max(0.0, reentry * 0.7 + 0.3);
    vec3 rockColor = mix(crustDark, crustWarm, smoothstep(0.28, 0.82, rockNoise)) * shade;

    // Physical thermal gradient for molten fissures.
    vec3 crimson = vec3(0.78, 0.08, 0.02);
    vec3 orange = vec3(1.0, 0.44, 0.06);
    vec3 whiteHot = vec3(1.0, 0.94, 0.65);
    vec3 magmaColor = mix(crimson, orange, smoothstep(0.15, 0.65, magma));
    magmaColor = mix(magmaColor, whiteHot, smoothstep(0.68, 0.98, magma));

    vec3 color = mix(rockColor, magmaColor * 1.35, magma);

    // Leading reentry bow-shock heating on the front hemisphere.
    float frontGlow = smoothstep(-0.1, 0.92, reentry);
    float plasmaStreaks = noise3(samplePos * 2.2 - vec3(0.0, time * 2.6, 0.0));
    float shockIntensity = frontGlow * (0.45 + 0.55 * plasmaStreaks) * (0.65 + 0.35 * colorData.g);
    color = mix(color, mix(orange, whiteHot, frontGlow * plasmaStreaks), clamp(shockIntensity * 0.82, 0.0, 0.92));

    // Incandescent Fresnel rim so the meteor silhouette blazes against any sky.
    float ndotv = clamp(abs(dot(normalize(viewNormal), normalize(viewDir))), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 2.25);
    color += mix(orange, whiteHot, frontGlow * 0.7) * fresnel * 1.15;

    vec4 outColor = vec4(clamp(color, 0.0, 1.5), colorData.a) * ColorModulator;
    fragColor = apply_fog(
        outColor,
        sphericalVertexDistance,
        cylindricalVertexDistance,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd,
        FogColor
    );
}
