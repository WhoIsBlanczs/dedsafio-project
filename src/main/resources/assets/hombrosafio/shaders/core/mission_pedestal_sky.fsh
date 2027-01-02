#version 150

uniform float GameTime;
uniform vec2 ScreenSize;

uniform mat4 ModelViewMat;
uniform mat4 TextureMat;
uniform vec4 ColorModulator;
uniform vec3 ModelOffset;


in vec3 skyDir;

out vec4 fragColor;

float hash2(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

vec2 cubeFaceUV(vec3 d, out float faceId) {
    vec3 ad = abs(d);
    if (ad.y >= ad.x && ad.y >= ad.z) {
        faceId = d.y > 0.0 ? 0.0 : 1.0;
        return d.xz / max(ad.y, 1e-4);
    } else if (ad.x >= ad.z) {
        faceId = d.x > 0.0 ? 2.0 : 3.0;
        return vec2(d.z, d.y) / max(ad.x, 1e-4);
    } else {
        faceId = d.z > 0.0 ? 4.0 : 5.0;
        return vec2(d.x, d.y) / max(ad.z, 1e-4);
    }
}

vec3 rainbowColor(float h) {
    float x = fract(h) * 6.0;
    vec3 rgb = clamp(abs(mod(x + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
    return mix(vec3(0.25), rgb, 0.85);
}

void main() {
    float seconds = ColorModulator.x;
    float voidAlpha = clamp(ColorModulator.y, 0.0, 1.0);
    float burstFlash = clamp(ColorModulator.z, 0.0, 1.0);

    vec3 dir = normalize(skyDir);
    float faceId;
    vec2 faceUv = cubeFaceUV(dir, faceId);

    // Deep pitch-black cosmic void with a faint prism-tinted horizon haze.
    vec3 rgb = vec3(0.0025, 0.0025, 0.009);
    float horizon = exp(-pow((dir.y - 0.05) / 0.16, 2.0)) * smoothstep(-0.08, 0.02, dir.y);
    float hueWave = fract(atan(dir.z, dir.x) / 6.2831853 + seconds * 0.04);
    rgb += rainbowColor(hueWave) * horizon * 0.08;

    // Layer 1: Dense crisp twinkling starfield.
    vec2 starGrid = faceUv * 46.0 + vec2(faceId * 13.7, faceId * 31.3);
    vec2 sCell = floor(starGrid);
    vec2 sLocal = fract(starGrid) - vec2(0.2 + 0.6 * hash2(sCell + 9.1), 0.2 + 0.6 * hash2(sCell + 41.3));
    float sRand = hash2(sCell);
    float starSpot = smoothstep(0.11, 0.0, length(sLocal)) * step(0.91, sRand);
    float twinkle = 0.60 + 0.40 * sin(seconds * (2.5 + 3.5 * fract(sRand * 17.0)) + sRand * 90.0);
    vec3 starTint = mix(vec3(0.76, 0.90, 1.0), vec3(1.0, 0.96, 0.72), fract(sRand * 29.0));
    rgb += starTint * starSpot * twinkle * 1.15;

    // Layer 2: Multicolor neon bokeh dots (cyan, magenta, emerald, gold, violet) drifting skyward.
    vec2 driftUv = (faceUv + vec2(0.0, -seconds * 0.014)) * 5.6 + vec2(faceId * 37.3, faceId * 23.9);
    vec2 bCell = floor(driftUv);
    vec2 bLocal = fract(driftUv) - vec2(0.28 + 0.44 * hash2(bCell + 6.3), 0.28 + 0.44 * hash2(bCell + 71.1));
    float bRand = hash2(bCell + 109.0);
    if (bRand > 0.855) {
        float bDist = length(bLocal);
        float bSize = 0.16 + 0.14 * fract(bRand * 43.0);
        float bGlow = exp(-pow(bDist / (bSize * 0.55), 2.0)) * (1.0 - smoothstep(bSize * 0.7, bSize, bDist));
        vec3 bokehCol = rainbowColor(fract(bRand * 19.7));
        rgb += bokehCol * bGlow * 0.82;
    }

    // Prismatic flash pulse at climax.
    rgb += vec3(0.14, 0.22, 0.16) * burstFlash;

    fragColor = vec4(rgb, voidAlpha);
}
