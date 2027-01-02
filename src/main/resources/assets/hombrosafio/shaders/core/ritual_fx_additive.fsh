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
    return exp(-d * d * 2.2);
}

void main() {
    float time = GameTime * 1200.0;
    float mode = vertexColor.r;
    float param = vertexColor.g;
    float seed = vertexColor.b;
    float globalAlpha = vertexColor.a;

    vec3 cyan = vec3(0.06, 0.96, 0.92);
    vec3 azure = vec3(0.10, 0.56, 0.96);
    vec3 lime = vec3(0.84, 1.0, 0.22);
    vec3 mint = vec3(0.74, 1.0, 0.88);
    vec3 indigo = vec3(0.10, 0.14, 0.52);

    vec3 rgb = vec3(0.0);
    float alpha = 0.0;

    if (mode < 0.14) {
        // Act 1: Braided neon sky halo rings and central glowing mint-white soul orb.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);
        if (param < 0.5) {
            float spin = ang - time * 2.6 + seed * 6.2831853;
            float outer = ringBand(r, 0.80 + 0.025 * sin(spin * 2.0), 0.028);
            float inner = ringBand(r, 0.67 - 0.02 * cos(spin * 3.0), 0.019) * (0.45 + 0.55 * sin(spin * 1.5));
            float glow = exp(-pow((r - 0.77) / 0.09, 2.0)) * 0.18;
            float colorPhase = 0.5 + 0.5 * sin(spin);
            rgb = mix(mix(azure, cyan, 0.60), lime, smoothstep(0.22, 0.85, colorPhase));
            rgb = mix(rgb, vec3(0.95, 1.0, 0.92), outer * 0.16);
            alpha = clamp((outer * 0.92 + inner * 0.75 + glow) * (1.0 - smoothstep(0.92, 1.0, r)), 0.0, 1.0);
        } else {
            float core = exp(-r * r * 16.0);
            float aura = exp(-r * r * 4.5) * (1.0 - smoothstep(0.65, 1.0, r));
            rgb = mix(cyan, mint, smoothstep(0.15, 0.85, core));
            rgb = mix(rgb, vec3(1.0), smoothstep(0.60, 0.95, core));
            alpha = clamp(core * 1.1 + aura * 0.72, 0.0, 1.0);
        }
    } else if (mode < 0.28) {
        // Act 2: Descending razor-sharp luminous cyan/lime square frame & ground slam perimeter.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float boxDist = max(abs(p.x), abs(p.y));
        float ang = atan(p.y, p.x);
        float rimCenter = 0.915;
        float sharpRail = exp(-pow((boxDist - rimCenter) / 0.024, 2.0));
        float softGlow = exp(-pow((boxDist - rimCenter) / 0.085, 2.0)) * 0.52;
        float pulse = 0.75 + 0.25 * sin(ang * 4.0 - time * 5.2 + seed * 6.2831853);
        float edgeSpark = 0.65 + 0.35 * sin((p.x + p.y) * 18.0 - time * 9.0);
        rgb = mix(cyan, lime, 0.5 + 0.5 * sin(ang * 2.0 + time * 3.0));
        rgb = mix(rgb, vec3(0.92, 1.0, 0.94), sharpRail * 0.58 * edgeSpark);
        alpha = clamp((sharpRail * 1.15 + softGlow) * pulse * (1.0 - smoothstep(0.97, 1.0, boxDist)), 0.0, 1.0);
    } else if (mode < 0.42) {
        // Act 3-4: Huge concentric aurora ground ripples and translucent deep indigo pool.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);
        float edgeMask = 1.0 - smoothstep(0.84, 1.0, r);
        if (param < 0.5) {
            float centerClear = smoothstep(0.10, 0.26, r);
            float swirl = 0.5 + 0.5 * sin(ang * 2.0 + r * 8.0 - time * 1.4);
            rgb = mix(indigo * 0.85, vec3(0.05, 0.24, 0.44), swirl * 0.55);
            rgb = mix(rgb, vec3(0.16, 0.08, 0.42), smoothstep(0.55, 0.95, r) * 0.65);
            alpha = clamp((0.36 + 0.28 * swirl) * centerClear * edgeMask, 0.0, 1.0);
        } else {
            float wob1 = 0.018 * sin(ang * 2.0 - time * 2.1);
            float wob2 = 0.022 * cos(ang * 3.0 + time * 1.7);
            float arc1 = smoothstep(-0.35, 0.85, sin(ang + r * 5.5 - time * 2.2));
            float arc2 = smoothstep(-0.45, 0.85, cos(ang * 1.0 - r * 7.0 + time * 1.8));

            float anchorRing = ringBand(r, 0.145, 0.015) * 1.25;
            float ringA = ringBand(r, 0.29 + wob1, 0.044) * (0.50 + 0.72 * arc1);
            float ringB = ringBand(r, 0.46 + wob2, 0.056) * (0.42 + 0.78 * arc2);
            float ringC = ringBand(r, 0.65 - wob1, 0.064) * (0.45 + 0.78 * arc1);
            float ringD = ringBand(r, 0.82 + wob2 * 0.7, 0.048) * (0.36 + 0.70 * arc2);

            vec3 colA = mix(cyan, lime, 0.5 + 0.5 * sin(ang * 2.0 - time * 2.4));
            vec3 colB = mix(lime, cyan, 0.5 + 0.5 * cos(ang * 2.0 + time * 1.8));
            vec3 colC = mix(cyan, lime, 0.5 + 0.5 * sin(ang - time * 1.9 + 1.5));

            vec3 sumRgb = cyan * anchorRing
                + colA * ringA
                + colB * ringB
                + colC * ringC
                + mix(azure, lime, 0.55) * ringD;
            float rawSum = anchorRing + ringA + ringB + ringC + ringD;
            rgb = sumRgb / max(rawSum, 1e-3);
            alpha = clamp(rawSum * edgeMask * 1.25, 0.0, 1.0);
        }
    } else if (mode < 0.56) {
        // Act 4: Fast 3D gyroscopic neon lime-cyan comet orbits around the bonfire.
        float across = abs(texCoord0.y * 2.0 - 1.0);
        float wire = exp(-across * across * 7.0);
        float phase = fract(texCoord0.x - time * (0.48 + 0.16 * seed) + seed * 1.7);
        float comet = smoothstep(0.18, 0.94, phase) * (1.0 - smoothstep(0.96, 1.0, phase));
        float trail = 0.26 + 0.95 * comet;
        float head = smoothstep(0.84, 0.97, phase) * (1.0 - smoothstep(0.97, 1.0, phase));
        rgb = mix(cyan, vec3(0.45, 1.0, 0.24), 0.58 + 0.42 * phase);
        rgb = mix(rgb, vec3(0.96, 1.0, 0.90), head * 0.85);
        alpha = clamp(wire * trail, 0.0, 1.0);
    } else if (mode < 0.70) {
        // Act 3-4: Translucent aurora shockwave dome and inner bonfire dome shell.
        float h = clamp(texCoord0.y, 0.0, 1.0);
        float ang = texCoord0.x * 6.2831853;
        float rim = smoothstep(0.0, 0.16, h) * (1.0 - smoothstep(0.55, 1.0, h));
        float band = 0.65 + 0.35 * sin(ang * 3.0 + h * 7.0 - time * 2.2 + seed * 6.28);
        rgb = mix(cyan, lime, smoothstep(0.15, 0.85, h * 0.7 + 0.3 * sin(ang * 2.0 - time)));
        alpha = clamp(rim * band * 0.78, 0.0, 1.0);
    } else if (mode < 0.82) {
        // Act 4 & 5: Floating bokeh orbs / 4-point cross sparkles, and giant supernova cross flash.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        if (param >= 0.5) {
            float armX = exp(-abs(p.y) * 19.0) * (1.0 - smoothstep(0.06, 1.0, abs(p.x)));
            float armY = exp(-abs(p.x) * 19.0) * (1.0 - smoothstep(0.06, 1.0, abs(p.y)));
            float diag = exp(-abs(p.x - p.y) * 28.0) * exp(-abs(p.x + p.y) * 28.0);
            float core = exp(-r * r * 18.0);
            float glow = exp(-r * r * 4.2) * (1.0 - smoothstep(0.65, 1.0, r));
            float rays = clamp(armX + armY + diag * 0.5, 0.0, 1.3);
            rgb = mix(vec3(0.45, 0.96, 1.0), vec3(1.0), clamp(core + rays * 0.75, 0.0, 1.0));
            alpha = clamp(rays * 0.95 + core * 1.1 + glow * 0.45, 0.0, 1.0);
        } else if (seed < 0.65) {
            float orb = exp(-r * r * 5.2) * (1.0 - smoothstep(0.65, 1.0, r));
            rgb = seed < 0.36 ? vec3(0.96, 0.90, 0.24) : vec3(0.26, 0.96, 0.90);
            alpha = clamp(orb, 0.0, 1.0);
        } else {
            float crossX = exp(-abs(p.y) * 14.0) * (1.0 - smoothstep(0.05, 0.95, abs(p.x)));
            float crossY = exp(-abs(p.x) * 14.0) * (1.0 - smoothstep(0.05, 0.95, abs(p.y)));
            float center = exp(-r * r * 14.0);
            rgb = mix(vec3(1.0, 0.95, 0.42), mint, center * 0.6);
            alpha = clamp(crossX + crossY + center, 0.0, 1.0);
        }
    } else {
        // Act 6: Volumetric golden-lime radial god-rays sunburst behind the descending player.
        vec2 p = texCoord0 * 2.0 - 1.0;
        float r = length(p);
        float ang = atan(p.y, p.x);
        float rayA = pow(0.5 + 0.5 * cos(ang * 7.0 + time * 0.48 + seed * 6.28), 2.8);
        float rayB = pow(0.5 + 0.5 * cos(ang * 13.0 - time * 0.65 + seed * 3.1), 4.0);
        float shafts = 0.20 + 0.85 * rayA + 0.70 * rayB;
        float radial = exp(-r * 2.35) * (1.0 - smoothstep(0.58, 1.0, r));
        float core = exp(-r * r * 24.0);
        rgb = mix(vec3(0.68, 0.94, 0.14), vec3(0.98, 1.0, 0.72), clamp(core + rayB * 0.35, 0.0, 1.0));
        alpha = clamp((shafts * radial * 0.88 + core * 0.95), 0.0, 1.0);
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
