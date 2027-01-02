#version 150

uniform mat4 ModelViewMat;
uniform mat4 TextureMat;
uniform vec4 ColorModulator;
uniform vec3 ModelOffset;


in vec3 skyDir;

out vec4 fragColor;

const float PI = 3.14159265;
const float RIFT_HALF_LENGTH = 1.25;

const vec3 VOID = vec3(0.018, 0.0, 0.006);
const vec3 WINE = vec3(0.20, 0.0, 0.006);
const vec3 CRIMSON = vec3(0.62, 0.01, 0.015);
const vec3 SCARLET = vec3(0.96, 0.14, 0.10);
const vec3 ROSE = vec3(1.0, 0.45, 0.40);
const vec3 PLUM = vec3(0.13, 0.0, 0.01);
const vec3 EMBER = vec3(1.0, 0.38, 0.08);

const mat2 OCTAVE = mat2(1.6, 1.2, -1.2, 1.6);

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float hash13(vec3 p3) {
    p3 = fract(p3 * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 5; i++) {
        value += amplitude * noise(p);
        p = OCTAVE * p;
        amplitude *= 0.5;
    }
    return value / 0.96875;
}

float ridged(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 4; i++) {
        float n = 1.0 - abs(noise(p) * 2.0 - 1.0);
        value += amplitude * n * n;
        p = OCTAVE * p;
        amplitude *= 0.5;
    }
    return value / 0.9375;
}

vec3 shoulder(vec3 color) {
    const float KNEE = 0.7;
    float peak = max(color.r, max(color.g, color.b));
    if (peak <= KNEE) return color;
    float compressed = KNEE + (1.0 - KNEE) * (1.0 - exp(-(peak - KNEE) / (1.0 - KNEE)));
    return color * (compressed / peak);
}

mat2 rot(float a) {
    float c = cos(a);
    float s = sin(a);
    return mat2(c, -s, s, c);
}

float heartbeat(float t) {
    float phase = fract(t / 1.6);
    return exp(-pow((phase - 0.04) / 0.03, 2.0)) + 0.55 * exp(-pow((phase - 0.19) / 0.04, 2.0));
}

vec3 vortex(vec2 p, float r, float t, vec2 so, float pulse) {
    // E centro gira mÃ¡s rÃ¡pido y eso pone a las nubes en espiral
    vec2 q = rot(2.2 / (r + 0.3) - t * 0.10) * p;

    vec2 warp = vec2(fbm(q * 1.6 + so + vec2(0.0, t * 0.04)),
                     fbm(q * 1.6 - so + vec2(5.2, -t * 0.035)));
    float clouds = fbm(q * 2.3 + warp * 1.7 + vec2(t * 0.02, 0.0));

    float angle = atan(p.y, p.x + 1e-6);
    float arms = 0.5 + 0.5 * sin(3.0 * angle - 4.5 * log(r + 0.05) + t * 0.35 + clouds * 3.5);
    float armWeight = smoothstep(0.15, 0.7, r) * (1.0 - smoothstep(2.4, 3.1, r));

    float density = clamp(clouds * 0.85 + (arms - 0.5) * 0.55 * armWeight, 0.0, 1.0);
    density = smoothstep(0.18, 0.92, density);

    vec3 color = mix(VOID, WINE, smoothstep(0.0, 0.3, density));
    color = mix(color, CRIMSON, smoothstep(0.28, 0.68, density));
    color = mix(color, SCARLET, smoothstep(0.62, 0.95, density) * 0.85);
    color = mix(color, PLUM, (1.0 - density) * smoothstep(0.45, 0.85, warp.x) * 0.7);
    color += EMBER * smoothstep(0.78, 1.0, clouds) * 0.18;

    if (density > 0.0) {
        float veins = pow(ridged(q * 3.2 + warp * 2.4 - vec2(t * 0.03)), 4.0);
        color += ROSE * veins * density * (0.25 + 0.45 * pulse);
    }

    float eye = 1.0 - smoothstep(0.08, 0.40, r);
    float wall = exp(-pow((r - 0.40) / 0.13, 2.0));
    color = mix(color, VOID * 0.4, eye * 0.9);
    color += SCARLET * wall * (0.18 + 0.22 * pulse) * (0.6 + 0.4 * clouds);

    vec2 ep = rot(1.4 / (r + 0.25) - t * 0.22) * p * 9.0;
    vec2 cell = floor(ep);
    float h = hash12(cell + so * 3.0);
    if (h > 0.93) {
        vec2 spot = vec2(hash12(cell + 17.3), hash12(cell + 41.7)) - 0.5;
        float d = length(fract(ep) - 0.5 - spot * 0.6);
        float twinkle = 0.5 + 0.5 * sin(t * (2.0 + h * 6.0) + h * 50.0);
        color += EMBER * smoothstep(0.09, 0.0, d) * twinkle * smoothstep(0.3, 0.8, r) * 1.4;
    }

    return ColorModulator.z < 0.0 ? color * (0.92 + 0.12 * pulse) : color * color * (0.60 + 0.08 * pulse) + color * 0.32;
}

float stars(vec3 dir, float scale, float threshold, float radius, float halo, float t) {
    vec3 g = dir * scale;
    vec3 cell = floor(g);
    float h = hash13(cell);
    if (h < threshold) return 0.0;
    vec3 offset = vec3(hash13(cell + 11.1), hash13(cell + 23.7), hash13(cell + 37.3)) - 0.5;
    float d = length(fract(g) - 0.5 - offset * 0.4);
    float twinkle = 0.7 + 0.3 * sin(t * (1.5 + h * 4.0) + h * 80.0);
    float brightness = 0.8 + 2.2 * (h - threshold) / (1.0 - threshold);
    return (smoothstep(radius, 0.0, d) + halo * exp(-d * 9.0)) * twinkle * brightness;
}

const int CAB_W = 112;
const int CAB_H = 72;
const uint CAB_COLOR[64] = uint[64](0x0u, 0x3624b2u, 0xf6d628u, 0xe22228u, 0x34d6d0u, 0x61b145u, 0xe88a79u, 0x971b77u, 0xa36c25u, 0xf8841du, 0x27a4a0u, 0x92ce26u, 0x8025c4u, 0x64d179u, 0xc66a5eu, 0xffac4cu, 0xc0a31fu, 0x601d96u, 0xc42296u, 0x719f20u, 0x5233a9u, 0xf59888u, 0xa03e67u, 0xfeb828u, 0xbe6a19u, 0xf08845u, 0x722b9du, 0x4227aau, 0x3830d6u, 0x6f2bb2u, 0xd98070u, 0xee7e1eu, 0xd9722au, 0x2a25a5u, 0xf0606u, 0xfcfafau, 0x9456a1u, 0xb01a1fu, 0x4c9a4du, 0xe49c8cu, 0xa6ddd7u, 0x4e255eu, 0xb97163u, 0x884d42u, 0xb04a46u, 0x6b3987u, 0xbf7887u, 0x542b25u, 0x7c262au, 0x83a44fu, 0x742f5cu, 0x904c19u, 0xa05d51u, 0x9c3b3bu, 0x8f723bu, 0xc87e6fu, 0x502d78u, 0x508a70u, 0x904665u, 0x6e3b34u, 0xd78c7cu, 0xa67094u, 0x8a3032u, 0x7049a1u);
const uvec4 CAB[404] = uvec4[404](
    uvec4(0x3c000000u, 0xe79e7bcu, 0xed6cb2cu, 0x1e18619eu),
    uvec4(0x37df7b0eu, 0x2aabcf3cu, 0x3c9ebefbu, 0x2bbbc041u),
    uvec4(0x92466ebu, 0xc30c449u, 0x92495d7u, 0x175c9249u),
    uvec4(0xb2cb249u, 0x95d84cbu, 0x15a09249u, 0x61acb15u),
    uvec4(0x619eb2cu, 0xe78619eu, 0x30c9ab95u, 0x2cb166b0u),
    uvec4(0x2cb2cb2cu, 0x6u, 0x0u, 0x27186f00u),
    uvec4(0x271a79e7u, 0x2cd1e186u, 0x37b2cb2cu, 0x3cf3cdf7u),
    uvec4(0x34efbaaau, 0x1d741067u, 0x61bbaddu, 0xc4583d5u),
    uvec4(0x95d730cu, 0x9249249u, 0xd2495d7u, 0x92132cbu),
    uvec4(0x9249257u, 0x2cb15568u, 0x1ed2c186u, 0x679e186u),
    uvec4(0x30555386u, 0x2cb0efb0u, 0x2cb3ed6cu, 0x55555eu),
    uvec4(0x0u, 0x6f00000u, 0x1e9e79c6u, 0x3efbeb2cu),
    uvec4(0x2cb2cd7eu, 0x3cdf7decu, 0x3baaaf3cu, 0x1d6fbaebu),
    uvec4(0x3bef2aedu, 0x93d5c46u, 0x95d7249u, 0x9249249u),
    uvec4(0x92495d7u, 0x175c9249u, 0x54c95c9u, 0x155688e3u),
    uvec4(0x3b186d34u, 0x679e7abu, 0xe386186u, 0x1579e79eu),
    uvec4(0x35d75d6cu, 0x1555eb2cu, 0x15u, 0x0u),
    uvec4(0x2c79ef3cu, 0x3eb2cb2cu, 0x2cd75d7eu, 0x37decb2cu),
    uvec4(0x2af3cf37u, 0x3beebeeau, 0x3baeb75du, 0x9186efbu),
    uvec4(0x17249249u, 0x25949257u, 0x18618965u, 0x9249258u),
    uvec4(0x92495d7u, 0x3455519eu, 0x6186555u, 0x1e7aa786u),
    uvec4(0x1e18619eu, 0x1e79554eu, 0x2cb2c55eu, 0x2cb2cfb5u),
    uvec4(0xed6cu, 0x0u, 0x2cb35000u, 0x3ed4eb2cu),
    uvec4(0x35d75d7eu, 0x2caebaf5u, 0x3cf37df7u, 0x2beeaabcu),
    uvec4(0x2baf26fbu, 0x6efbeebu, 0x17249246u, 0x25949257u),
    uvec4(0x90c30c3u, 0x18609249u, 0x92495d7u, 0x1519e249u),
    uvec4(0x6555ad5u, 0x2a79e786u, 0x61b779eu, 0x2754edc6u),
    uvec4(0x1ac30c30u, 0x2cb2cb16u, 0x30f9675du, 0x0u),
    uvec4(0x3e000000u, 0x279fcf2cu, 0x2bfbefacu, 0x2cb2baebu),
    uvec4(0x37df7b2cu, 0x2aabcf3cu, 0x326edeebu, 0x2b76baebu),
    uvec4(0x925b6ebu, 0x252575c9u, 0x30c30e5u, 0x9249243u),
    uvec4(0x95d8609u, 0x6249249u, 0x15e95546u, 0x6b0e7a7u),
    uvec4(0x3779ede7u, 0xedc61bcu, 0x30c9a75du, 0x1d75d770u),
    uvec4(0x1d75d596u, 0x75du, 0x0u, 0x3cf3cf00u),
    uvec4(0x3befbaf4u, 0x35d75afbu, 0x37b2cb2cu, 0x3cf3cdf7u),
    uvec4(0x3befb38eu, 0x1a75d75bu, 0x16ebaddu, 0x92575c9u),
    uvec4(0x30c30e5u, 0x92430c3u, 0x9249249u, 0x9249258u),
    uvec4(0x155465d7u, 0x6195574u, 0x1ea9e79eu, 0x3cf06ddeu),
    uvec4(0x1d6beab7u, 0x30c1d75du, 0x3e75d69au, 0x1d76cfbeu),
    uvec4(0x0u, 0x3cf00000u, 0x379e7f3cu, 0x35d75fbeu),
    uvec4(0x2cb2cd75u, 0x3cf37decu, 0x2ba8ef1eu, 0x1d6fbeebu),
    uvec4(0x1bf3c91du, 0x175c99e7u, 0x30d21c9u, 0x30c30c3u),
    uvec4(0x9249249u, 0x9402249u, 0x55d7249u, 0x155688e3u),
    uvec4(0x1e186186u, 0x679e7aau, 0x3eab7186u, 0x1acb0c30u),
    uvec4(0x1ac30c30u, 0x1d6bef9du, 0x69du, 0x0u),
    uvec4(0x2c3acb3eu, 0x3efbed4eu, 0xeb3efbeu, 0x37dc619eu),
    uvec4(0x2af3cf3cu, 0x2daebeeau, 0x3c6c1041u, 0x175ee6e7u),
    uvec4(0x12487249u, 0x30c30d2u, 0x92490c3u, 0x2089249u),
    uvec4(0x95d7402u, 0x288c9249u, 0x6d34555u, 0x1e7abec6u),
    uvec4(0x3718619eu, 0x1ac1a74eu, 0x1d6b275du, 0x1d75675du),
    uvec4(0xc30f9du, 0x0u, 0x2cb2c000u, 0x2cb2cb2cu),
    uvec4(0x34fbefacu, 0x618619eu, 0x3cf37df7u, 0x2beeaabcu),
    uvec4(0x1ffc9ebu, 0x1bafcf1bu, 0x72495d7u, 0x3492492u),
    uvec4(0x90c30c3u, 0x2249249u, 0x17402082u, 0x9249257u),
    uvec4(0x2c555a09u, 0x34b061acu, 0x619e19eu, 0x1d74edc6u),
    uvec4(0x1dc9a75du, 0x2cb1669du, 0xed6cb1du, 0x6u),
    uvec4(0x3c000000u, 0x279e7f3cu, 0x67b7b1eu, 0x2c39e186u),
    uvec4(0x37df7b2cu, 0x2aabcf3cu, 0x149ebefbu, 0x2b764741u),
    uvec4(0x9249babu, 0x12492487u, 0x30c3492u, 0x9249243u),
    uvec4(0x2082082u, 0x9249402u, 0x15a09249u, 0x61acb15u),
    uvec4(0x619eb2cu, 0xe18619eu, 0x30c309d5u, 0x2cb2cb30u),
    uvec4(0xeb2cb2cu, 0x6555u, 0x0u, 0x2719e79eu),
    uvec4(0x27555555u, 0x2cfb539eu, 0x37b2cb2cu, 0x3cf3cdf7u),
    uvec4(0x2befbaaau, 0x1a74107cu, 0x91bbaddu, 0x12487249u),
    uvec4(0x12492492u, 0x92430c3u, 0x2082089u, 0x9402082u),
    uvec4(0x238c5249u, 0x34d15568u, 0x1eafb186u, 0x618679eu),
    uvec4(0x30555386u, 0x2cb157b0u, 0x2cb3efb5u, 0x15555555u),
    uvec4(0x15u, 0x3cf3c000u, 0x2c39e9fcu, 0x3efbeb2cu),
    uvec4(0x2cb2cd7eu, 0x3cdf7decu, 0x3baaaf3cu, 0x1d77beebu),
    uvec4(0x3befbaebu, 0x71c9245u, 0x12492492u, 0x30d2492u),
    uvec4(0x2082249u, 0x2082082u, 0x5249410u, 0x155688e3u),
    uvec4(0x3b186d34u, 0x679e7abu, 0x1e386186u, 0x1579e79eu),
    uvec4(0x3efb5d5eu, 0x63acb2cu, 0x6195u, 0x3c000000u),
    uvec4(0x2cb2cddeu, 0x3eb2cb2cu, 0x2cd75d75u, 0x37decb2cu),
    uvec4(0x2af3cf37u, 0x3beebeeau, 0x3baeb69du, 0x9246efbu),
    uvec4(0x124921c7u, 0x12492492u, 0x20890d2u, 0x2082082u),
    uvec4(0x9410082u, 0x34555189u, 0x6186555u, 0x1e7aa186u),
    uvec4(0x3718619eu, 0x2cf9554eu, 0x2cb2c55eu, 0x2cb2cb2cu),
    uvec4(0xefbed6cu, 0x0u, 0x2cb3ec80u, 0x3ed679ceu),
    uvec4(0x2bd75d7eu, 0x2cb2caebu, 0x3cf37df7u, 0x2baeaabcu),
    uvec4(0x2baeb6dbu, 0x2eefbcabu, 0xc451249u, 0xc30c30cu),
    uvec4(0xb30c30cu, 0xb2cb2cbu, 0x132cb2cbu, 0x15b975d3u),
    uvec4(0x6555e95u, 0x2a186386u, 0x61b779eu, 0x2e74edc6u),
    uvec4(0x1dc30c30u, 0x2cb1669du, 0x3275d75du, 0xc30u),
    uvec4(0x1e000000u, 0x279fcf3cu, 0x2befbfb7u, 0x2cb35aebu),
    uvec4(0x37df7b2cu, 0x2aabcf3cu, 0x1d6edefbu, 0x2b76badau),
    uvec4(0x112496ebu, 0xc30c311u, 0xc30c30cu, 0xb2cb11cu),
    uvec4(0xb2cb2cbu, 0x175d34cbu, 0x15ad5546u, 0x6386195u),
    uvec4(0x3779ea86u, 0x2adfcf3cu, 0x1a75d75du, 0x1d75d772u),
    uvec4(0x1d75a75du, 0x75d75du, 0x0u, 0x3cf3cf00u),
    uvec4(0x3befbf27u, 0x35d75d7eu, 0x37b2cb2cu, 0x3cf3cdf7u),
    uvec4(0x3baeb38eu, 0x1d75d77bu, 0x17b9b52eu, 0xc311257u),
    uvec4(0xc30c30cu, 0x411c70cu, 0xb2cb2cbu, 0x174cb2cbu),
    uvec4(0x158c5249u, 0x6195574u, 0x1ea86186u, 0x3c18679eu),
    uvec4(0x30c3eab7u, 0x30c1d75au, 0x3e75ac30u, 0x1d75dfbeu),
    uvec4(0x6beu, 0x3c780000u, 0x2c9e7f3cu, 0x35d75fbeu),
    uvec4(0x2cb2cd7eu, 0x1e7b7decu, 0x3baaaf3cu, 0x107beebu),
    uvec4(0x2e9fcf1du, 0x112575e7u, 0xc30c30cu, 0x1c71c30cu),
    uvec4(0xb2c4104u, 0xb2cb2cbu, 0x52495d3u, 0x155688e3u),
    uvec4(0x3b186d34u, 0x679e7abu, 0x3eab7186u, 0x1acb0c30u),
    uvec4(0x1d69ac30u, 0x1d75df9du, 0xfb0c32u, 0x3b000000u),
    uvec4(0x2cb2cb35u, 0x3eb35b2cu, 0x6b3efbeu, 0x37dc6186u),
    uvec4(0x2af3cf37u, 0x3caebeeau, 0x3c041054u, 0x925b6e7u),
    uvec4(0xc30c449u, 0x1c70c30cu, 0x410471cu, 0xb2cb2c4u),
    uvec4(0x92532cbu, 0x28249249u, 0x6d34555u, 0x1e7abec6u),
    uvec4(0x3718619eu, 0x1d75d74eu, 0x1d75d75du, 0x1d76c59du),
    uvec4(0x6fbef96u, 0x6u, 0x2cddef00u, 0x2cb2cb2cu),
    uvec4(0x6d7efacu, 0x1e186186u, 0x3cf37df7u, 0x3beeaabcu),
    uvec4(0x1fe79f4u, 0x1bad4f2eu, 0x11249249u, 0x1c30c30cu),
    uvec4(0x471c71cu, 0xb104104u, 0x94cb2cbu, 0x9249249u),
    uvec4(0x2c555a09u, 0x2cb061acu, 0x618619eu, 0x1d74edc6u),
    uvec4(0x1dc3075du, 0x2cb2cb1du, 0x15d6cb16u, 0x6186u),
    uvec4(0x3c780000u, 0x279e7186u, 0x61a71a7u, 0x2cb2cd1eu),
    uvec4(0x37df7b2cu, 0x2aabcf3cu, 0x19f4efbu, 0x2b75d741u),
    uvec4(0xf5461bbu, 0xc311458u, 0x1c71c71cu, 0x410411cu),
    uvec4(0x132cb104u, 0x95c9213u, 0x15a09249u, 0x61acb15u),
    uvec4(0x619ed2cu, 0xe18679eu, 0x3ec30555u, 0x35b2cb0eu),
    uvec4(0x157acb3eu, 0x15555555u, 0x0u, 0x2719e79eu),
    uvec4(0x371a79e7u, 0x2cfbefb5u, 0x37b2cb2cu, 0x3cf3cdf7u),
    uvec4(0x2befbaaau, 0x2b75d06du, 0x311bbeddu, 0x114583d5u),
    uvec4(0x1c71c70cu, 0x411c71cu, 0x4104104u, 0x176134cbu),
    uvec4(0x238c54c9u, 0x34d15568u, 0x1eafb186u, 0x618679eu),
    uvec4(0x3e55e386u, 0x357957acu, 0x153b5d75u, 0x6555555u),
    uvec4(0x555u, 0x3cf3c000u, 0x2cb2c79eu, 0x35fbeb2cu),
    uvec4(0x2cb2cd75u, 0x3cdf7decu, 0x3baaaf3cu, 0x1d77beebu),
    uvec4(0x3befbaebu, 0x9249186u, 0x1c861458u, 0x1c71c71cu),
    uvec4(0x4104104u, 0x1898a284u, 0x6789249u, 0x15574555u),
    uvec4(0x1e186186u, 0x679e7aau, 0x1539e186u, 0x1579e795u),
    uvec4(0x3ed6cb2cu, 0x35b2cb2cu, 0x18618eu, 0x2a000000u),
    uvec4(0x2cb2cb2cu, 0x35fb5b2cu, 0x2cd75d75u, 0x37debaecu),
    uvec4(0x2af3cf37u, 0x1beebeeau, 0x3baebaddu, 0x9186efbu),
    uvec4(0x21ac9249u, 0x1c71c861u, 0x410471cu, 0xa28a104u),
    uvec4(0x9249276u, 0x34555186u, 0x1e186555u, 0x1e7aa79eu),
    uvec4(0x3718619eu, 0x30c1554eu, 0x2cb2c3beu, 0x2c5acb2cu),
    uvec4(0x3ec30facu, 0x3eu, 0x3cb3e000u, 0x3eb279fcu),
    uvec4(0x2baebfbeu, 0x2cb2cb2bu, 0x3cf37df7u, 0x3baeaabcu),
    uvec4(0x2baf26edu, 0x1baeb76bu, 0x924925bu, 0x21878209u),
    uvec4(0x471c861u, 0xa28a284u, 0x9249239u, 0x1551b559u),
    uvec4(0x1e9e7767u, 0x379c6b0eu, 0x6f3779eu, 0x1d74edc6u),
    uvec4(0x1dc30c9au, 0x1659d75du, 0x1d75d75du, 0x1af9au),
    uvec4(0x3c000000u, 0x3c9fcf3cu, 0x2befbefbu, 0x2cb35d6bu),
    uvec4(0x37df7b2cu, 0xe3bcf3cu, 0x1d6dbefbu, 0x2b76bb5du),
    uvec4(0x92416ebu, 0x185c9249u, 0x2186186bu, 0xa28a2a1u),
    uvec4(0x95d8d8au, 0x1559249u, 0x2776755bu, 0x2cb2cb0eu),
    uvec4(0x37ddede7u, 0x2adfcf3cu, 0x1d75d75du, 0x1d75ac9du),
    uvec4(0x1afbe75du, 0x3e75d75du, 0x0u, 0x3cf3cf00u),
    uvec4(0x3efb79e7u, 0x35d75d75u, 0x37b2cb2cu, 0x3c7bcf37u),
    uvec4(0x3baeba8eu, 0x2475d6fbu, 0x279dbf3cu, 0x1f7dedeau),
    uvec4(0x86177dfu, 0x36dabac8u, 0x1f5d8208u, 0x3d9df7dfu),
    uvec4(0x300679c1u, 0x1eb3efbeu, 0x37d279e7u, 0x3cf3cdf7u),
    uvec4(0x30c3eaaau, 0x30c1acb0u, 0x3efbec30u, 0x2cb2cd7eu),
    uvec4(0xfacu, 0x2cf80000u, 0x359e7f3cu, 0x35d75fbeu),
    uvec4(0xeb2cb3eu, 0x3c7b7ddeu, 0x3baaaf3cu, 0x107beebu),
    uvec4(0x279fcb81u, 0x1edea9e7u, 0x177df7dfu, 0x1f5d77d7u),
    uvec4(0x177df7dfu, 0x1f7df7d7u, 0x3e9c1f67u, 0x3cd7ec30u),
    uvec4(0x27f27f27u, 0x3cdf7df4u, 0x3eaaaf3cu, 0x30c30c30u),
    uvec4(0x3ec30fbeu, 0x35d7efbeu, 0xfb5b2cu, 0x2a000000u),
    uvec4(0x2cb2cb2cu, 0x3eb2cb2cu, 0x67b4fbeu, 0x37dc6186u),
    uvec4(0x2af3cf37u, 0x27aebeeau, 0x1b041ffcu, 0x279e7f1du),
    uvec4(0x1f9e7f3cu, 0x3c9df7dfu, 0x197d75deu, 0x1f7df7e7u),
    uvec4(0x35b3c9e7u, 0x3cdfec35u, 0x3ed5e9fcu, 0x37df4d7eu),
    uvec4(0x2af3cf3cu, 0x2cb2cfaau, 0x3efbefb5u, 0x3efbefbeu),
    uvec4(0x30d75d75u, 0x0u, 0x1ef3cf00u, 0x2cb0e79eu),
    uvec4(0x678ed6cu, 0x2c39e186u, 0x3cf37df7u, 0x3beeaabcu),
    uvec4(0x3c9e79ebu, 0x1d75d77du, 0x149e79e7u, 0x1f7df7fdu),
    uvec4(0x175def27u, 0x1f7e765fu, 0x35b1e7dfu, 0x27f35d75u),
    uvec4(0x2c9e779eu, 0x349eafb5u, 0x3cf3cdf7u, 0x2cd6aabcu),
    uvec4(0x35d6cb2cu, 0x3efbed75u, 0x35b2cfbeu, 0xc35u),
    uvec4(0x1e780000u, 0x1556719eu, 0xe7a7555u, 0x2cb2cfb5u),
    uvec4(0x37df7b2cu, 0x2aabcf3cu, 0x1041efbu, 0x3cf279ffu),
    uvec4(0x3cf3c764u, 0x2bafb064u, 0x1ea857e0u, 0x5db4d34u),
    uvec4(0x35d7e81fu, 0x30c30d75u, 0x27f3cf3cu, 0x1e7bcde7u),
    uvec4(0x3cdf7aa7u, 0x2aabcf3cu, 0x2cb2cb2cu, 0x2cd7efbeu),
    uvec4(0x35b2cb2cu, 0xb2cb0eu, 0x0u, 0x27186f1eu),
    uvec4(0x2cb1e9e7u, 0x35fbefbeu, 0x37b2cb2cu, 0x3cf3cdf7u),
    uvec4(0x32efbaaau, 0x3cf0105bu, 0x279fcf3cu, 0x349e7f3cu),
    uvec4(0x3105baebu, 0x34d34f37u, 0x3efbec6au, 0x30d75d35u),
    uvec4(0x3c7bcd30u, 0x3cf353bcu, 0x37d37d37u, 0x3cf3cf3cu),
    uvec4(0x35d75aaau, 0x3efbed75u, 0x2ccadf3eu, 0x3c9e7d6cu),
    uvec4(0x32u, 0x377bc000u, 0x2cb2cb2cu, 0x35d7eb2cu),
    uvec4(0x2cb2cd75u, 0x3cdf7decu, 0x3bab7f3cu, 0x228afbfbu),
    uvec4(0x34aebaf7u, 0x279e79e7u, 0x1bf3cf3cu, 0x349fcf01u),
    uvec4(0x35f3cd34u, 0x377a79f4u, 0x3c9e79fcu, 0x22b2cb0eu),
    uvec4(0x2b8a28a2u, 0x3cf3cdebu, 0x32aaaf3cu, 0x1075d7eu),
    uvec4(0x1bf726c1u, 0x1b041041u, 0x1bbdu, 0x0u),
    uvec4(0x2cb2cb35u, 0x35fbed4eu, 0x2bd75d75u, 0x37debaebu),
    uvec4(0x37f3cf37u, 0x2fbfbeeau, 0x2b8a28a2u, 0x27fdd76bu),
    uvec4(0x3cf3c9e7u, 0x3cf1d77cu, 0x3cd34d27u, 0x279e79fcu),
    uvec4(0x279e79e7u, 0x35b377a7u, 0x228a28a2u, 0x3cdebae2u),
    uvec4(0x2af3cf3cu, 0x1b04106au, 0x10416d1u, 0x14ffc9c1u),
    uvec4(0xfc1041u, 0x0u, 0x3cf1e000u, 0x3ede79fcu),
    uvec4(0x2baebefbu, 0x1edebaebu, 0x3cf3cdf7u, 0x3beeadfcu),
    uvec4(0x228a28afu, 0x78a28a2u, 0x3c9e775du, 0x2acbbf3cu),
    uvec4(0x34d1ef3cu, 0x3cd279f4u, 0x3c9e79fcu, 0x223a79fcu),
    uvec4(0x228a28a2u, 0x2bae28a2u, 0x37dfcf37u, 0x2edeaab7u),
    uvec4(0x35d756d4u, 0x3cf3ab35u, 0x279e79e7u, 0x27u),
    uvec4(0x3c000000u, 0x2bd3cf3cu, 0x2befbefbu, 0x3cf3cdf4u),
    uvec4(0x3cdf779eu, 0x2adfcf3cu, 0x228afefbu, 0x228a28a2u),
    uvec4(0x27ea28a2u, 0x3bf279e7u, 0x1ef3cabbu, 0x279f4d34u),
    uvec4(0x229dedf4u, 0x22d3cb22u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x3cf37aebu, 0x2aab7df7u, 0x279e7df7u, 0x2cb35d5eu),
    uvec4(0x27d75b2cu, 0x279e7u, 0x0u, 0x2bdde780u),
    uvec4(0x279f7aebu, 0x3cf3cf27u, 0x37aebaf4u, 0x3cf3cf37u),
    uvec4(0x2fefbab7u, 0x228a28a2u, 0x228a28a2u, 0x27d228a2u),
    uvec4(0x3cd34f27u, 0x2aaaa7bcu, 0x22d349e7u, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x37aeb8a2u, 0x37df7f3cu),
    uvec4(0x279e7aaau, 0x279e79e7u, 0x3ef279e7u, 0x279e79feu),
    uvec4(0x0u, 0x3cf00000u, 0x279e79e7u, 0x3bae79e7u),
    uvec4(0x2bafbefbu, 0x3cf37debu, 0x3bab7f3cu, 0x228a2bfbu),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x34f3b8a2u, 0x2a7bcf34u),
    uvec4(0x349e7aaau, 0x228a28b4u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x2b8a28a2u, 0x37f3cdebu, 0x27aaadf7u, 0x279e79e7u),
    uvec4(0x279e79e7u, 0x279e79e7u, 0x9e7u, 0x0u),
    uvec4(0x349e79e7u, 0x2baebafbu, 0x3cf2aefbu, 0x37dfcf3cu),
    uvec4(0x37f3cf3cu, 0x22bfbeeau, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x3cf34d22u, 0x27d34d1eu, 0x228b4d27u),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x228a28a2u, 0x3cdebae2u),
    uvec4(0x2adf7dfcu, 0x3befbeeau, 0x279e7d3bu, 0x279e79e7u),
    uvec4(0xf279e7u, 0x0u, 0x3befa000u, 0x2bafbefbu),
    uvec4(0x3cf3cf2au, 0x27f3cf3cu, 0x3cf3cdf7u, 0x3beeadfcu),
    uvec4(0x228a28afu, 0x228a28a2u, 0x228a28a2u, 0x279e28a2u),
    uvec4(0x279fc9e7u, 0x279fcf27u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x2bae28a2u, 0x37dfcf37u, 0x2baeaab7u),
    uvec4(0x3befbefbu, 0x279e4efbu, 0x19e79e7u, 0x0u),
    uvec4(0x0u, 0x3cf3cd3bu, 0xef3cf3cu, 0x37c30c30u),
    uvec4(0x3cdf79e7u, 0x2adfcf3cu, 0x228afefbu, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x3c9e79e7u, 0x3cf279e7u),
    uvec4(0x228a29e7u, 0x228a28a2u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x3cf37aebu, 0x2aab7df7u, 0x107ab2cu, 0x1e29041u),
    uvec4(0x1041041u, 0x64u, 0x0u, 0x3cf3c000u),
    uvec4(0x2cb2af3cu, 0x30c30b2cu, 0x37f3cd30u, 0x37df7df7u),
    uvec4(0x2fefbaaau, 0x228a28a2u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x279e78a2u, 0x228a28bcu, 0x229e7f3cu, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x37aeb8a2u, 0x37df7f3cu),
    uvec4(0x386c1aaau, 0x104105bu, 0x1b75d75u, 0xedb041u),
    uvec4(0x0u, 0x3a000000u, 0x30c30c35u, 0x3ec30d6cu),
    uvec4(0x1ed75d75u, 0x37df7df7u, 0x3baaadf7u, 0x228a2bfbu),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x278a28a2u, 0x228bc9e7u),
    uvec4(0x27f3c8a2u, 0x228a28a7u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x2b8a28a2u, 0x37f3cdebu, 0x14aaadf7u, 0x3efbef81u),
    uvec4(0x35fbefbeu, 0x35b2cb2cu, 0x32u, 0x0u),
    uvec4(0x30c2c000u, 0x30c30c30u, 0x30d75c30u, 0x37df5d70u),
    uvec4(0x2adf7df7u, 0x22bfbeeau, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x3c9e79e2u, 0x3c8a28a2u, 0x228a79fcu),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x228a28a2u, 0x3cdebae2u),
    uvec4(0x2adf7dfcu, 0x3efbed6au, 0x3efbefbeu, 0x35d75fbeu),
    uvec4(0x32d6cu, 0x0u, 0x2c000000u, 0x30c30c30u),
    uvec4(0x30c30c30u, 0x3efbec30u, 0x37df7df7u, 0x3beeaab7u),
    uvec4(0x228a28afu, 0x228a28a2u, 0x228a28a2u, 0x279e28a2u),
    uvec4(0x228a28afu, 0x3cf228a2u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x2bae28a2u, 0x37dfcf37u, 0x2adeaab7u),
    uvec4(0x3efbefb5u, 0x35fbefbeu, 0xb35d75u, 0x0u),
    uvec4(0x0u, 0x30c30b00u, 0x30c30c30u, 0x2cb2cb3eu),
    uvec4(0x37df7fbeu, 0x2aab7df7u, 0x228afefbu, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x228a29e7u, 0x228a28a2u),
    uvec4(0x228a2f3cu, 0x228a28a2u, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x3cf37aebu, 0x2aab7df7u, 0x37df7df7u, 0x3efb5d2au),
    uvec4(0x2cb2cb35u, 0x2cu, 0x0u, 0x35d40000u),
    uvec4(0x3ec30c30u, 0x2cb3efbeu, 0x3779edceu, 0x37df7df7u),
    uvec4(0x2fefbab7u, 0x2fbefbefu, 0x2fbefbefu, 0x2fbefbefu),
    uvec4(0x229e7befu, 0x228a28a2u, 0x22f3c8a2u, 0x228a28a2u),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x37aeb8a2u, 0x37df7f3cu),
    uvec4(0x3cf3caaau, 0x37df7dfcu, 0x2adf7df7u, 0x2cb34u),
    uvec4(0x0u, 0x0u, 0x30c30d75u, 0x35d75fb0u),
    uvec4(0x1e79e79eu, 0x37df7df7u, 0x8ab7df7u, 0x2fbf3610u),
    uvec4(0x2fbefbefu, 0x2fbefbefu, 0x27befbefu, 0x228a28a7u),
    uvec4(0x3c8a28a2u, 0x228a28bcu, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x1022f8a2u, 0x37f3cdc8u, 0x3caaadf7u, 0x3cf3cf3cu),
    uvec4(0x37dfcf3cu, 0x37df7df7u, 0x0u, 0x0u),
    uvec4(0x35b2d000u, 0x35d75d75u, 0x2baebfb5u, 0x37debaebu),
    uvec4(0x3cf3cf3cu, 0x1862005bu, 0x3bafbaebu, 0x2fbefbefu),
    uvec4(0x3bfabfbeu, 0x228a28afu, 0x228a28a2u, 0x3efa28a2u),
    uvec4(0x2bafbbfeu, 0x2fbefbebu, 0x3befbeefu, 0x3c6c1efbu),
    uvec4(0x2adf7dfcu, 0x3efbef2au, 0x3c78eb3eu, 0x37df7f3cu),
    uvec4(0x37u, 0x0u, 0x0u, 0x35d75d6cu),
    uvec4(0x3befbefbu, 0x3efabaebu, 0x3cf3cdf7u, 0x1f6c1bbcu),
    uvec4(0x2feebd1fu, 0x2bafeafbu, 0x2feebfbeu, 0x228afeebu),
    uvec4(0x228a28a2u, 0x228a28a2u, 0x3efbefbeu, 0x3efafbfeu),
    uvec4(0x34aaaafeu, 0x1aebafbu, 0x37dfcb81u, 0x3ed2aab7u),
    uvec4(0x2cb3efbeu, 0x373acb2cu, 0x37df7u, 0x0u),
    uvec4(0x0u, 0x2baeb000u, 0x2caebaebu, 0x35d7efb5u),
    uvec4(0x3cdf7d75u, 0x16fcf3cu, 0x2bd2a7b7u, 0x2aaaad2bu),
    uvec4(0x2aaaadf4u, 0x37df7deau, 0x228a28a2u, 0x228a28a2u),
    uvec4(0x2aab78a2u, 0x2aaaaab7u, 0x37dfbaeau, 0x34af7f37u),
    uvec4(0x3c6c17dfu, 0x2aab7df7u, 0x30c30c2cu, 0x2cd37b2cu),
    uvec4(0x3ed6cb2cu, 0x0u, 0x0u, 0x34b80000u),
    uvec4(0x2cb2cdf4u, 0x3efbeb2cu, 0x2ad75fbeu, 0x2aaaaaaau),
    uvec4(0x2779e041u, 0x279ebae7u, 0x37f3caaau, 0x3cf37df7u),
    uvec4(0x2bdf7f3cu, 0x37df7debu, 0x3cdf7aebu, 0x37dfcdf7u),
    uvec4(0x3bdf7aaau, 0x3cf279fbu, 0x17df9e7u, 0x2aab4a81u),
    uvec4(0x30c2caaau, 0x37b3ec30u, 0x3edf7df7u, 0x2bfbeu),
    uvec4(0x0u, 0x0u, 0x3cf3cf3cu, 0x35b37f3cu),
    uvec4(0x30c35d75u, 0x2ffb0c30u, 0x1efc1a6fu, 0x279e79fcu),
    uvec4(0x349e79eau, 0x27f3cdfbu, 0x279e79e7u, 0x279ebd3cu),
    uvec4(0x3cd2b9e7u, 0x27f3c9e7u, 0x2bdfcf27u, 0x2a9ebaf4u),
    uvec4(0x3c9e79e7u, 0x30a41fdeu, 0x3efbed7bu, 0x3efbec30u),
    uvec4(0x30fb5df7u, 0x2cb3ec30u, 0x0u, 0x0u),
    uvec4(0x3cf3c000u, 0x3cf3c1a7u, 0x35d6cf3cu, 0x30c3efbeu),
    uvec4(0x107beecu, 0x279e779eu, 0x27debae7u, 0x3baebaf4u),
    uvec4(0x279e79fcu, 0x27f2bf27u, 0x3c9e79e7u, 0x3c9fcaf7u),
    uvec4(0x2af279fcu, 0x2baf4ab7u, 0x279ebaf7u, 0x179e9e7u),
    uvec4(0x3efafc01u, 0x3efb5b3eu, 0x3efbefbeu, 0x3efbec3eu),
    uvec4(0xd6cu, 0x0u, 0x27000000u, 0x61bc9e7u),
    uvec4(0x3cf27186u, 0x35d7cf3cu, 0x38bfefbeu, 0x279deb81u),
    uvec4(0x3bee79e7u, 0x2bdde79eu, 0x279fbeebu, 0x2bf3c9e7u),
    uvec4(0x279e79fcu, 0x3cd37f27u, 0x279fcf3cu, 0x379e7aebu),
    uvec4(0x3bede79eu, 0x69e79fcu, 0x30e01f5eu, 0x2cb2cb2cu),
    uvec4(0x3ec30c30u, 0x30c3efbeu, 0xcbec30u, 0x0u),
    uvec4(0x0u, 0x3cf00000u, 0x27186f3cu, 0x3cf279e7u),
    uvec4(0x30d5e555u, 0x1f7c106fu, 0x3b9e79e7u, 0x1e79e7bbu),
    uvec4(0x34eeb79eu, 0x3bf2779eu, 0x2779e7bbu, 0x279fcf27u),
    uvec4(0x1edebafcu, 0x34af79e7u, 0x1e79e79eu, 0x279fbedeu),
    uvec4(0x1b6db9e7u, 0x2cb35c1bu, 0x30c3eb3eu, 0x3efbefb0u),
    uvec4(0x30c30u, 0x0u, 0x0u, 0x0u),
    uvec4(0x34000000u, 0x1557beebu, 0x15186555u, 0x1d77ad15u),
    uvec4(0x27f3c7d9u, 0x1e7abae7u, 0x3b79e79eu, 0x3479e7bbu),
    uvec4(0x1e7abef4u, 0x3cf279deu, 0x2bd3c9e7u, 0x279e7d34u),
    uvec4(0x1e79eefbu, 0x2bade79eu, 0x1b1861a7u, 0x2cc1b6dbu),
    uvec4(0x3ed6cb2cu, 0x37dfefbeu, 0xdf7u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x3bec0000u),
    uvec4(0x656aefbu, 0x1aac6186u, 0x3cf279ddu, 0x34aeaf3cu),
    uvec4(0x1e79e79eu, 0x1e7bbef7u, 0x2bafbedeu, 0x279de79eu),
    uvec4(0x69e7186u, 0x27aebaf4u, 0x37efb9e7u, 0x1e79e79eu),
    uvec4(0x69e7af4u, 0x2905b6c6u, 0x3efbefafu, 0x30c30c30u),
    uvec4(0x2cu, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x2bfbbf80u, 0x63abaebu),
    uvec4(0x271a477au, 0x2bd2b786u, 0x1e79556bu, 0x27efb79eu),
    uvec4(0x3beebd1eu, 0x1e79e186u, 0x271869e7u, 0x2b9e71a7u),
    uvec4(0x6574eebu, 0x1e79eaebu, 0x27aeb79eu, 0x1b7869e7u),
    uvec4(0x35d7bc01u, 0x30c30facu, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x3e000000u, 0x2bd6cb3eu, 0x675ad2cu, 0x2bac6186u),
    uvec4(0x1557c546u, 0x3b39e195u, 0x2bd1e56bu, 0x1e186efbu),
    uvec4(0x655579eu, 0x15195546u, 0x34eebad5u, 0x1eeeb195u),
    uvec4(0x3b79e79eu, 0x1e9e79f4u, 0x3ac2905eu, 0xb2aaacu),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x2bac0000u),
    uvec4(0x1db2caebu, 0x618619du, 0x15555b2cu, 0x1e795795u),
    uvec4(0x6555d06u, 0x6546af4u, 0x15186186u, 0x15546195u),
    uvec4(0x1e195546u, 0x2b195d3bu, 0x1e79e7abu, 0x279e7efbu),
    uvec4(0x2a0547bcu, 0xab7df7u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0xeaebac0u, 0x619db74u),
    uvec4(0x15aeb186u, 0x1e795555u, 0x151867abu, 0x6af4195u),
    uvec4(0x6186195u, 0x6195546u, 0x15546555u, 0x15d3e786u),
    uvec4(0x1e7b7ac6u, 0x27aeb79eu, 0x179f9e7u, 0x37df7f01u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x6000000u, 0x1dac6186u, 0x1e1a719du, 0x15a95d2bu),
    uvec4(0x679e555u, 0xeede546u, 0x6195546u, 0x1555518eu),
    uvec4(0x6555186u, 0x3bade555u, 0x1eef4574u, 0x2adde79eu),
    uvec4(0x1f9e79e7u, 0x37f3d05fu, 0xdf7u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x15546000u),
    uvec4(0x279ddb74u, 0x2bf3c186u, 0x655556bu, 0x1557bd1eu),
    uvec4(0x15546d06u, 0x1518e186u, 0x15186555u, 0x2b555195u),
    uvec4(0x3b577eebu, 0x2bd1e7bbu, 0x2bf3c9e7u, 0x3c054aebu),
    uvec4(0x37dfcu, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x1daf055eu, 0x3cf1f7d4u),
    uvec4(0x1ed2bf3cu, 0x3b79e79eu, 0x2bd1e56bu, 0x6186546u),
    uvec4(0x6555186u, 0x27195546u, 0x279ebae7u, 0x349fcee7u),
    uvec4(0x37de7aebu, 0x2022baf4u, 0x37dfcfc1u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x3ef80000u, 0x1f7c106fu, 0x2b9e79fcu, 0x1e79e7abu),
    uvec4(0x1e9fbedeu, 0x6efbaf4u, 0x1579e786u, 0x279c6195u),
    uvec4(0x2baebdc6u, 0x27afc9e7u, 0x37efbd2au, 0x27d3cf27u),
    uvec4(0x3c0417dfu, 0x37u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x1a7bb00u),
    uvec4(0x279e77bfu, 0x1e7bbd27u, 0x3b79e79eu, 0x3baea7b4u),
    uvec4(0x1e7861bbu, 0x61a79deu, 0x2bd069e7u, 0x2b9e77b7u),
    uvec4(0x3baeadf4u, 0x279e79ebu, 0x1479e9e7u, 0x30bc1u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x3b000000u, 0x1e78107bu, 0x3b9e79e7u),
    uvec4(0x1e79e7bbu, 0x1e7bbedeu, 0x2bafbedeu, 0x279de79eu),
    uvec4(0x3c9e7186u, 0x277b7aebu, 0x34df7afcu, 0x2bd2baf4u),
    uvec4(0x279e79eau, 0x6c1b9eu, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x3f069bc0u, 0x279e7f1eu, 0x1e7bbee7u, 0x3baf779eu),
    uvec4(0x34d1e79eu, 0x1e79eafbu, 0x27f3c9e7u, 0x3cf2bf27u),
    uvec4(0x34afc9fcu, 0x1e7b49e7u, 0x279fbadeu, 0x3f79e9e7u),
    uvec4(0x1u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x1000000u, 0x279de801u),
    uvec4(0x34ef49e7u, 0x3779e79eu, 0x1e7b4efbu, 0x1eefbf27u),
    uvec4(0x3c9e779eu, 0x2bf279fcu, 0x279dedebu, 0x1e7bcaf4u),
    uvec4(0x3bd1e79eu, 0x279e79f4u, 0x6eeu, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x1f7d4000u, 0x2b9e7f3cu, 0x1e79e7abu),
    uvec4(0x1eefb79eu, 0x3bf2779eu, 0x2779e7bbu, 0x279fcf27u),
    uvec4(0x1edebafcu, 0x3bee79e7u, 0x1e79e79eu, 0x279ebadeu),
    uvec4(0x6db186u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x24000000u),
    uvec4(0x3cf3c1a7u, 0x1e7abafcu, 0x3b79e79eu, 0x3b79e7bbu),
    uvec4(0x1e7abafbu, 0x3cf279deu, 0x2bd069e7u, 0x279e7aebu),
    uvec4(0x1e79eefbu, 0x2bade79eu, 0x1b18619eu, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u),
    uvec4(0x0u, 0x0u, 0x0u, 0x0u));

// ------------------------------------------------------------ grieta del Momento Reviil con la cabeza dentro

/** Radianes de cielo por cada píxel de la imagen de la cabeza, y dónde queda su centro en la rejilla. */
const float CAB_ESCALA = 0.00305;
const vec2 CAB_CELDA = vec2(2.5);
const vec2 CAB_ORIGEN = vec2(100.0, -6.0);
const vec2 CAB_CENTRO = vec2(240.0, 93.0);

// espacio de dentro: azul y morado con estrellas blancas; las nubes corren despacio a lo largo de la grieta
vec3 riftSpace(vec2 q, vec3 dir, float t, vec2 so) {
    vec2 sp = q * 2.4 + so + vec2(t * 0.025, 0.0);
    float n = fbm(sp * 1.2);
    float w = fbm(sp * 2.4 + vec2(n * 2.0, -t * 0.03));
    vec3 color = mix(vec3(0.13, 0.12, 0.42), vec3(0.24, 0.22, 0.80), smoothstep(0.25, 0.75, n));
    color = mix(color, vec3(0.20, 0.36, 0.62), 0.75 * smoothstep(0.45, 0.80, w));
    color = mix(color, vec3(0.44, 0.24, 0.80), 0.60 * smoothstep(0.52, 0.85, n * 0.6 + w * 0.5));
    vec3 lejos = normalize(dir + vec3(t * 0.0012, 0.0, t * 0.0008));
    color += stars(lejos, 210.0, 0.965, 0.24, 0.0, t) * vec3(0.75, 0.82, 1.0) * 0.6;
    color += stars(lejos, 95.0, 0.965, 0.26, 0.12, t) * vec3(0.92, 0.94, 1.0) * 0.8;
    return color;
}

// línea central: serpentea despacio
float ejeGrieta(float u, float t, vec2 so, float open) {
    float quieta = (fbm(vec2(u * 2.0, so.x)) - 0.5) * 0.10;
    float rayo = (noise(vec2(u * 11.0, so.y)) - 0.5) * 0.035 * (1.0 - 0.9 * open);
    float serpentea = 0.020 * sin(u * 3.1 + t * 0.55 + so.x) + 0.010 * sin(u * 6.7 - t * 0.85 + so.y);
    return quieta + rayo + serpentea * open;
}

// medio ancho de cada orilla (lado: +1 o -1): las dos orillas ondulan cada una por su cuenta
float orillaGrieta(float u, float lado, float t, vec2 so) {
    float v = clamp(abs(u) / RIFT_HALF_LENGTH, 0.0, 1.0);
    float ancho = 0.150 * pow(1.0 - v * v, 0.55) + 0.058 * exp(-u * u / 0.17);
    float olas = 0.016 * sin(u * 7.5 + t * 0.90 + lado * 1.9 + so.x) + 0.009 * sin(u * 15.0 - t * 1.45 + lado * 4.1);
    float fijas = (noise(vec2(u * 5.0 + so.x, lado * 7.0 + so.y + t * 0.10)) - 0.5) * 0.040;
    return max(0.0, ancho + (olas + fijas) * smoothstep(1.0, 0.75, v));
}

// espiral roja que gira (centro 0, radio 1)
float espiral(vec2 e, float t) {
    float r = length(e);
    // a cuadritos, como el resto de la cara
    float a = atan(e.y, e.x + 1e-5) + t;
    float brazo = abs(fract(r * 2.6 - a / (2.0 * PI)) - 0.5);
    return step(brazo, 0.21) * step(r, 1.0);
}

// cabeza: devuelve color y opacidad en el punto h (radianes desde el centro de la grieta, y hacia arriba)
vec4 cabezaReviil(vec2 h, float t, float pulse) {
    // se asoma: sube y baja, se ladea, cabecea y mira a los lados
    float cabeceo = sin(t * 1.14) + 0.25 * sin(t * 2.28 + 0.8);
    float mirada = sin(t * 0.62 + 1.3);
    h -= vec2(0.016 * mirada, 0.026 * cabeceo);
    h = rot(0.045 * sin(t * 0.47 + 0.5)) * h;
    h /= 1.0 + 0.030 * sin(t * 0.80 + 2.0);
    vec2 s = h / CAB_ESCALA;
    // relieve: lo que está lejos del centro se aplasta o se estira según hacia dónde gira
    s.y *= 1.0 + 0.0011 * cabeceo * s.y;
    s.x *= 1.0 - 0.00045 * mirada * s.x;
    vec2 im = CAB_CENTRO + vec2(s.x, -s.y);

    ivec2 c = ivec2(floor((im - CAB_ORIGEN) / CAB_CELDA));
    if (c.x < 0 || c.y < 0 || c.x >= CAB_W || c.y >= CAB_H) return vec4(0.0);
    int n = c.y * CAB_W + c.x;
    uint grupo = CAB[n / 20][(n / 5) % 4];
    uint k = (grupo >> uint(6 * (n % 5))) & 63u;
    if (k == 0u) return vec4(0.0);
    uint p = CAB_COLOR[k];
    vec3 color = vec3(float((p >> 16u) & 255u), float((p >> 8u) & 255u), float(p & 255u)) / 255.0;

    // ojos: solo sobre lo negro de las cuencas, así las cejas los tapan
    if (max(color.r, max(color.g, color.b)) < 0.16 && im.y > 74.0 && im.y < 112.0) {
        float lado = im.x < 240.0 ? -1.0 : 1.0;
        vec2 ojo = vec2(lado < 0.0 ? 203.0 : 276.0, 93.0);
        vec2 e = (floor((im - ojo) / 1.25) + 0.5) * 1.25 / 18.0;
        float brilla = espiral(e * vec2(-lado, 1.0), t * 2.4);
        color = mix(color, vec3(0.92, 0.09, 0.17) * (0.9 + 0.25 * pulse), brilla);
    }

    // luz que cambia un poco al cabecear
    color *= 1.0 - 0.05 * cabeceo * clamp(s.y / 60.0, -1.0, 1.0);
    return vec4(color, 1.0);
}

vec4 grietaReviil(vec2 cp, float t, float line, float open, vec2 so, float pulse, vec3 fondo) {
    float u = cp.x;
    float v = cp.y;
    if (abs(u) > RIFT_HALF_LENGTH + 0.6 || abs(v) > 0.9) return vec4(fondo, 0.0);

    float eje = ejeGrieta(u, t, so, open);
    float d = v - eje;
    float lado = d >= 0.0 ? 1.0 : -1.0;
    float a = clamp(abs(u) / RIFT_HALF_LENGTH, 0.0, 1.0);
    float abierta = smoothstep(0.0, 1.0, clamp(open * 1.5 - a * 0.5, 0.0, 1.0));
    float ancho = orillaGrieta(u, lado, t, so) * abierta;
    float fuera = abs(d) - ancho;               // < 0 dentro
    if (a >= 1.0) fuera = max(fuera, length(vec2(abs(u) - RIFT_HALF_LENGTH, d)));

    float reveal = 1.0 - smoothstep(line * RIFT_HALF_LENGTH - 0.06, line * RIFT_HALF_LENGTH + 0.02, abs(u));
    float chispa = mix(0.55 + 0.45 * noise(vec2(t * 14.0, so.x)), 1.0, open);
    float marco = (1.0 - smoothstep(RIFT_HALF_LENGTH + 0.05, RIFT_HALF_LENGTH + 0.5, abs(u))) * (1.0 - smoothstep(0.45, 0.85, abs(v)));
    float fuerza = line * chispa * reveal * marco;

    vec3 color = fondo;
    float alfa = 0.0;
    if (fuera < 0.0 && ancho > 0.002) {
        color = riftSpace(cp, normalize(vec3(cp.x, 1.0, cp.y)), t, so);
        vec4 cab = cabezaReviil(vec2(u, v - ejeGrieta(0.0, t, so, open)), t, pulse);
        color = mix(color, cab.rgb, cab.a);
        // las orillas encendidas bañan de rojo lo que hay dentro
        color = mix(color, vec3(1.0, 0.16, 0.13), 0.75 * exp(fuera / 0.016));
        color += vec3(0.30, 0.02, 0.02) * exp(fuera / 0.05) * (0.7 + 0.3 * pulse);
        color = mix(fondo, color, reveal);
        alfa = reveal;
    }

    // orilla de neón: núcleo casi blanco, franja roja y resplandor ancho por fuera
    float e = abs(fuera);
    float nucleo = exp(-pow(e / (0.0036 + 0.0028 * open), 2.0)) * fuerza;
    float franja = exp(-e / 0.013) * fuerza;
    float halo = fuera > 0.0 ? exp(-fuera / 0.085) * fuerza * (0.55 + 0.20 * pulse) * (0.35 + 0.65 * open) : 0.0;
    color = mix(color, vec3(0.86, 0.01, 0.02), clamp(halo, 0.0, 1.0));
    color = mix(color, vec3(1.0, 0.13, 0.12), clamp(franja * 1.15, 0.0, 1.0));
    color = mix(color, vec3(1.0, 0.88, 0.90), clamp(nucleo * 1.1, 0.0, 1.0));
    return vec4(color, max(alfa, clamp(max(nucleo, max(franja, halo)), 0.0, 1.0)));
}

void main() {
    vec3 dir = normalize(skyDir);
    float t = ColorModulator.x;
    float spread = ColorModulator.y;
    float line = ColorModulator.z;
    float open = ColorModulator.w;
    float fade = ModelOffset.x;
    float seed = ModelOffset.y;
    float sweep = ModelOffset.z;
    vec2 so = vec2(seed * 173.0, seed * 59.0);

    float r = acos(clamp(dir.y, -1.0, 1.0));
    float horizontal = length(dir.xz);
    vec2 p = horizontal > 1e-5 ? dir.xz / horizontal * r : vec2(0.0);

    float frontBase = spread * 2.45 - 0.25 + sweep * 1.6;

    if (r > frontBase + 0.6) discard;

    float pulse = heartbeat(t);
    vec3 color = vortex(p, r, t, so, pulse);

    color = mix(color, CRIMSON * 0.8 + EMBER * 0.1, exp(-pow(dir.y / 0.12, 2.0)) * 0.45);
    color *= mix(0.35, 1.0, smoothstep(-0.35, 0.05, dir.y));

    float alpha = 1.0;
    float noiseReach = 0.4 * min(spread * 5.0, 1.0);
    if (r >= frontBase - noiseReach - 0.9) {
        float frontNoise = (fbm(p * 1.4 + so * 2.0 + vec2(t * 0.05)) - 0.5) * 0.8;
        float front = frontBase + frontNoise * min(spread * 5.0, 1.0);
        float cover = 1.0 - smoothstep(front - 0.16, front, r);
        float maturity = 1.0 - smoothstep(front - 0.9, front - 0.05, r);
        color = mix(mix(VOID, WINE, 0.35), color, maturity);
        float burning = exp(-pow((r - front) / 0.06, 2.0)) * (1.0 - smoothstep(0.8, 1.0, spread)) * step(0.001, spread);
        color += SCARLET * burning * 0.9;
        alpha = max(cover, burning * 0.85);
    }

    color = shoulder(color);
    // Negative line is the orange preset: same vortex geometry, no crack branch.
    if (line < 0.0) color = vec3(color.r, max(color.g, color.r * 0.48), color.b * 0.12);

    if (line > 0.0) {
        vec4 g = grietaReviil(rot(seed * 2.0 * PI) * p, t, line, open, so, pulse, color);
        color = g.rgb;
        alpha = max(alpha, g.a);
    }

    fragColor = vec4(min(color, vec3(1.0)), clamp(alpha * fade, 0.0, 1.0));
}
