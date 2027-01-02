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

void main() {
    float seconds = ColorModulator.x;
    float cosmicAlpha = clamp(ColorModulator.y, 0.0, 1.0);
    float flashAmount = clamp(ColorModulator.z, 0.0, 1.0);

    vec3 dir = normalize(skyDir);
    float faceId;
    vec2 faceUv = cubeFaceUV(dir, faceId);

    // Pitch-black cosmic night backdrop with subtle indigo-teal-lime aurora veil near the horizon.
    vec3 rgb = vec3(0.0025, 0.004, 0.012);
    float horizon = exp(-pow((dir.y - 0.06) / 0.15, 2.0)) * smoothstep(-0.08, 0.02, dir.y);
    float wave = 0.5 + 0.5 * sin(dir.x * 4.5 + dir.z * 3.8 + seconds * 0.35);
    vec3 auroraHorizon = mix(vec3(0.03, 0.03, 0.14), vec3(0.03, 0.20, 0.24), wave);
    auroraHorizon = mix(auroraHorizon, vec3(0.18, 0.24, 0.05), smoothstep(0.65, 1.0, wave) * 0.45);
    rgb += auroraHorizon * horizon * 0.42;

    // Layer 1: Dense crisp twinkling starfield without zenith distortion.
    vec2 starGrid = faceUv * 44.0 + vec2(faceId * 17.3, faceId * 29.1);
    vec2 sCell = floor(starGrid);
    vec2 sLocal = fract(starGrid) - vec2(0.2 + 0.6 * hash2(sCell + 11.7), 0.2 + 0.6 * hash2(sCell + 43.9));
    float sRand = hash2(sCell);
    float starSpot = smoothstep(0.11, 0.0, length(sLocal)) * step(0.915, sRand);
    float twinkle = 0.65 + 0.35 * sin(seconds * (2.2 + 3.0 * fract(sRand * 19.0)) + sRand * 80.0);
    vec3 starTint = mix(vec3(0.75, 0.90, 1.0), vec3(1.0, 0.96, 0.68), fract(sRand * 37.0));
    rgb += starTint * starSpot * twinkle * 1.15;

    // Layer 2: Sparse bright 4-point cross sparkle stars.
    vec2 crossGrid = faceUv * 12.0 + vec2(faceId * 31.7, faceId * 13.3);
    vec2 cCell = floor(crossGrid);
    vec2 cLocal = fract(crossGrid) - vec2(0.25 + 0.5 * hash2(cCell + 7.1), 0.25 + 0.5 * hash2(cCell + 53.3));
    float cRand = hash2(cCell + 91.0);
    if (cRand > 0.925) {
        float cTwinkle = 0.72 + 0.28 * sin(seconds * 2.8 + cRand * 50.0);
        float cCore = exp(-dot(cLocal, cLocal) * 95.0);
        float cArmX = exp(-abs(cLocal.y) * 42.0) * (1.0 - smoothstep(0.0, 0.28, abs(cLocal.x)));
        float cArmY = exp(-abs(cLocal.x) * 42.0) * (1.0 - smoothstep(0.0, 0.28, abs(cLocal.y)));
        vec3 crossTint = fract(cRand * 23.0) < 0.55 ? vec3(1.0, 0.94, 0.45) : vec3(0.45, 0.98, 0.95);
        rgb += crossTint * (cCore + (cArmX + cArmY) * 0.75) * cTwinkle;
    }

    // Layer 3: Soft yellow-gold and aqua-cyan sky bokeh orbs drifting slowly skyward.
    vec2 driftUv = (faceUv + vec2(0.0, -seconds * 0.012)) * 5.2 + vec2(faceId * 41.3, faceId * 19.7);
    vec2 bCell = floor(driftUv);
    vec2 bLocal = fract(driftUv) - vec2(0.28 + 0.44 * hash2(bCell + 5.9), 0.28 + 0.44 * hash2(bCell + 67.1));
    float bRand = hash2(bCell + 123.0);
    if (bRand > 0.87) {
        float bDist = length(bLocal);
        float bSize = 0.18 + 0.14 * fract(bRand * 41.0);
        float bGlow = exp(-pow(bDist / (bSize * 0.55), 2.0)) * (1.0 - smoothstep(bSize * 0.7, bSize, bDist));
        vec3 bokehColor = fract(bRand * 17.0) < 0.62 ? vec3(0.92, 0.88, 0.24) : vec3(0.26, 0.88, 0.92);
        rgb += bokehColor * bGlow * 0.72;
    }

    // Supernova sky illumination pulse right before the soul descends.
    rgb += vec3(0.08, 0.18, 0.20) * flashAmount;

    fragColor = vec4(rgb, cosmicAlpha);
}
