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

float ringBand(float r, float center, float width) {
    float d = abs(r - center) / max(width, 1e-4);
    return exp(-d * d * 2.4);
}

vec3 rainbowColor(float h) {
    float x = fract(h) * 6.0;
    return clamp(abs(mod(x + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
}

vec3 wheelPalette(int sector) {
    if (sector == 0) return vec3(0.95, 0.16, 0.18); // Red
    if (sector == 1) return vec3(0.96, 0.62, 0.12); // Gold-amber
    if (sector == 2) return vec3(0.76, 0.92, 0.16); // Chartreuse
    if (sector == 3) return vec3(0.12, 0.88, 0.36); // Emerald
    if (sector == 4) return vec3(0.12, 0.82, 0.95); // Cyan
    if (sector == 5) return vec3(0.20, 0.36, 0.96); // Cobalt
    if (sector == 6) return vec3(0.56, 0.20, 0.94); // Indigo-violet
    return vec3(0.92, 0.22, 0.72);                  // Magenta
}

void main() {
    float time = GameTime * 1200.0;
    float mode = vertexColor.r;
    float param = vertexColor.g;
    float seed = vertexColor.b;
    float globalAlpha = vertexColor.a;

    vec3 rgb = vec3(0.0);
    float alpha = 0.0;

    if (mode < 0.18) {
        // Phase 1-3 (Translucent): 8-sector stained-glass multicolor rainbow floor wheel.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float expand = clamp(param, 0.0, 1.0);
        float outerR = mix(0.16, 0.94, expand);
        float innerR = 0.115;

        float rawAng = atan(p.y, p.x);
        float rotAng = mod(rawAng - time * 0.48 + 6.2831853, 6.2831853);
        float sectorPos = (rotAng / 6.2831853) * 8.0;
        int sectorIdx = int(floor(sectorPos)) & 7;
        float sectorFrac = fract(sectorPos);

        // Smooth angular feather across sector seams and dark stained-glass spoke dividers.
        vec3 colCur = wheelPalette(sectorIdx);
        vec3 colNext = wheelPalette((sectorIdx + 1) & 7);
        vec3 sectorCol = mix(colCur, colNext, smoothstep(0.92, 1.0, sectorFrac));

        float spokeDist = min(sectorFrac, 1.0 - sectorFrac) * max(r, 0.15);
        float spokeLine = smoothstep(0.008, 0.022, spokeDist);

        // Radial shading: glowing stained-glass sheen in middle/inner zones + deeper outer rim.
        float rNorm = clamp((r - innerR) / max(outerR - innerR, 1e-4), 0.0, 1.0);
        float glassGlow = 0.42 + 0.62 * exp(-pow((rNorm - 0.56) / 0.34, 2.0));
        float radialRay = 0.85 + 0.15 * sin(sectorFrac * 3.14159265 * 2.0);
        float rimBevel = ringBand(r, outerR - 0.018, 0.020);
        float pedestalCollar = ringBand(r, innerR, 0.022);

        float discMask = smoothstep(innerR - 0.025, innerR + 0.01, r) * (1.0 - smoothstep(outerR - 0.025, outerR + 0.025, r));
        vec3 fillRgb = sectorCol * glassGlow * radialRay * (0.28 + 0.72 * spokeLine);
        fillRgb = mix(fillRgb, vec3(0.03, 0.03, 0.05), (1.0 - spokeLine) * 0.82);
        fillRgb = mix(fillRgb, mix(sectorCol, vec3(1.0), 0.42), clamp(rimBevel * 0.85, 0.0, 1.0));
        fillRgb = mix(fillRgb, vec3(0.25, 0.96, 0.88), clamp(pedestalCollar, 0.0, 1.0));

        rgb = fillRgb;
        alpha = clamp(discMask * (0.86 + 0.14 * rimBevel) + pedestalCollar * 0.88, 0.0, 0.96);
    } else if (mode < 0.36) {
        // Phase 2 (Translucent): Indoor/outdoor pitch-black cosmic void dome & outer floor apron.
        if (param < 0.5) {
            vec2 p = texCoord0 * 2.0 - 1.0;
            float r = length(p);
            float outerMask = smoothstep(0.36, 0.46, r) * (1.0 - smoothstep(0.72, 1.0, r));
            vec2 grid = texCoord0 * 26.0;
            vec2 cell = floor(grid);
            vec2 loc = fract(grid) - vec2(0.25 + 0.5 * hash2(cell + 7.3), 0.25 + 0.5 * hash2(cell + 19.1));
            float sr = hash2(cell + 3.1);
            float star = smoothstep(0.14, 0.0, length(loc)) * step(0.90, sr);
            vec3 starCol = rainbowColor(fract(sr * 13.7));
            rgb = vec3(0.004, 0.005, 0.012) + starCol * star * 0.9;
            alpha = clamp(outerMask * 0.92, 0.0, 0.95);
        } else {
            float u = texCoord0.x;
            float v = clamp(texCoord0.y, 0.0, 1.0);
            float seamFade = smoothstep(0.0, 0.07, v);
            rgb = vec3(0.003, 0.003, 0.010);

            // Twinkling stars around the void dome walls and zenith.
            vec2 sg = vec2(u * 38.0, v * 19.0);
            vec2 sc = floor(sg);
            vec2 sl = fract(sg) - vec2(0.25 + 0.5 * hash2(sc + 11.1), 0.25 + 0.5 * hash2(sc + 53.7));
            float sr = hash2(sc + seed * 31.0);
            float tw = 0.65 + 0.35 * sin(time * (2.2 + 2.8 * fract(sr * 11.0)) + sr * 40.0);
            float st = smoothstep(0.12, 0.0, length(sl)) * step(0.89, sr);
            rgb += mix(vec3(0.78, 0.92, 1.0), vec3(1.0, 0.95, 0.72), fract(sr * 23.0)) * st * tw;

            // Drifting multicolor neon bokeh spots.
            vec2 bg = vec2(u * 14.0, v * 7.0 - time * 0.05);
            vec2 bc = floor(bg);
            vec2 bl = fract(bg) - vec2(0.3 + 0.4 * hash2(bc + 17.3), 0.3 + 0.4 * hash2(bc + 83.9));
            float br = hash2(bc + 97.0);
            if (br > 0.82) {
                float d = length(bl);
                float sz = 0.18 + 0.15 * fract(br * 29.0);
                float glow = exp(-pow(d / (sz * 0.55), 2.0)) * (1.0 - smoothstep(sz * 0.7, sz, d));
                rgb += rainbowColor(fract(br * 37.0)) * glow * 0.88;
            }
            alpha = clamp(0.95 * seamFade, 0.0, 0.96);
        }
    } else if (mode < 0.54) {
        // Phase 2 (Additive): Tall pale ice-blue vertical light pillars around the outer ring.
        float cx = abs(texCoord0.x * 2.0 - 1.0);
        float y = clamp(texCoord0.y, 0.0, 1.0);
        float core = exp(-cx * cx * 14.0);
        float halo = exp(-cx * cx * 3.4) * (1.0 - smoothstep(0.60, 1.0, cx));
        float vMask = smoothstep(0.0, 0.07, y) * (1.0 - smoothstep(0.68, 1.0, y));
        float flow = 0.82 + 0.18 * sin(y * 14.0 - time * 4.5 + seed * 6.2831853);
        rgb = mix(vec3(0.32, 0.62, 0.98), vec3(0.84, 0.95, 1.0), clamp(core * 1.15, 0.0, 1.0));
        alpha = clamp((core * 0.95 + halo * 0.48) * vMask * flow, 0.0, 1.0);
    } else if (mode < 0.72) {
        // Phase 3 (Additive): Blazing prismatic plasma orb atop the pedestal.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);

        float charge = clamp(param, 0.0, 1.0);
        float flameA = sin(ang * 7.0 + time * 10.5 + seed * 6.28) * 0.11;
        float flameB = cos(ang * 11.0 - time * 14.0) * 0.07;
        float flameR = max(r - (flameA + flameB) * (0.35 + 0.65 * charge), 0.0);

        float whiteCore = exp(-r * r * mix(11.0, 5.8, charge));
        float corona = exp(-flameR * flameR * mix(6.2, 3.1, charge)) * (1.0 - smoothstep(0.62, 1.0, r));
        float rays = pow(0.5 + 0.5 * cos(ang * 8.0 + time * 4.5), 4.0) * exp(-r * 3.4) * (0.25 + 0.75 * charge);

        float colorPhase = fract(ang / 6.2831853 + time * 0.75 + r * 0.35);
        vec3 plasmaTint = mix(vec3(0.98, 0.24, 0.82), vec3(0.24, 0.92, 1.0), 0.5 + 0.5 * sin(colorPhase * 12.56637));
        plasmaTint = mix(plasmaTint, vec3(1.0, 0.88, 0.25), 0.42 * (0.5 + 0.5 * cos(ang * 3.0 - time * 6.0)));

        rgb = mix(plasmaTint, vec3(1.0, 0.99, 0.92), clamp(whiteCore * 1.25 + rays * 0.35, 0.0, 1.0));
        alpha = clamp((whiteCore * 1.35 + corona * 1.05 + rays * 0.85) * (1.0 - smoothstep(0.84, 1.0, r)), 0.0, 1.0);
    } else if (mode < 0.86) {
        // Phase 2-3 (Additive): Floating multicolor neon bokeh & cross sparkles.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        vec3 col = rainbowColor(seed);
        if (fract(seed * 13.0) < 0.68) {
            float orb = exp(-r * r * 5.2) * (1.0 - smoothstep(0.65, 1.0, r));
            rgb = mix(col, vec3(1.0), orb * 0.25);
            alpha = clamp(orb, 0.0, 1.0);
        } else {
            float armX = exp(-abs(p.y) * 14.0) * (1.0 - smoothstep(0.05, 0.96, abs(p.x)));
            float armY = exp(-abs(p.x) * 14.0) * (1.0 - smoothstep(0.05, 0.96, abs(p.y)));
            float center = exp(-r * r * 15.0);
            rgb = mix(col, vec3(1.0), center * 0.65);
            alpha = clamp(armX + armY + center, 0.0, 1.0);
        }
    } else {
        // Phase 4 (Additive): Climax starburst shatter (param < 0.5) & emerald-cyan floor shockwave ring (param >= 0.5).
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);
        if (param < 0.5) {
            float rays = 0.25 + 0.75 * pow(0.5 + 0.5 * cos(ang * 8.0 + time * 4.0), 3.2);
            float core = exp(-r * r * 16.0);
            float glow = exp(-r * 4.8) * (1.0 - smoothstep(0.45, 0.92, r));
            vec3 burstCol = mix(vec3(0.95, 0.35, 0.90), vec3(0.32, 0.98, 0.78), 0.5 + 0.5 * sin(ang * 4.0));
            rgb = mix(burstCol, vec3(1.0, 0.98, 0.85), clamp(core * 1.15, 0.0, 1.0));
            alpha = clamp(core * 1.15 + glow * rays * 0.90, 0.0, 1.0);
        } else {
            float shockProg = clamp((param - 0.5) * 2.0, 0.0, 1.0);
            float waveR = mix(0.14, 0.93, shockProg);
            float wave = ringBand(r, waveR, 0.036);
            float trail = exp(-pow(max(waveR - r, 0.0) / 0.14, 2.0)) * step(r, waveR) * 0.42;
            rgb = mix(vec3(0.18, 0.98, 0.62), vec3(0.65, 1.0, 0.92), wave);
            alpha = clamp((wave * 1.15 + trail) * (1.0 - smoothstep(0.92, 1.0, r)), 0.0, 1.0);
        }
    }

    alpha *= globalAlpha;

    #ifdef OIT_ADDITIVE
    float fog = total_fog_value(
        sphericalVertexDistance,
        cylindricalVertexDistance,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd
    );
    vec4 color = vec4(rgb, alpha) * ColorModulator * (1.0 - fog);
    color.a = min(0.99, color.a);
    if (color.a <= 0.002) {
        discard;
    }
    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
    #else
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    #else
    color.rgb *= color.a;
    #endif
    fragColor = color;
    #endif
    #else
    vec4 color = vec4(rgb, alpha) * ColorModulator;
    if (color.a <= 0.003) {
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
    fragColor = apply_fog(
        color,
        sphericalVertexDistance,
        cylindricalVertexDistance,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd,
        fogColor
    );
    #endif
    #endif
}
