package com.example.minicraft.graphics

/**
 * ROYO CRAFT ™ V5 — Native OpenGL ES 3.0 / GLSL ES 3.00 PBR, Dynamic Shadow Map & Post-FX Shaders.
 *
 * All shaders strictly begin with `#version 300 es` at line 1, use universal `sampler2D`
 * depth comparison (manual 3x3 PCF) for rock-solid Adreno / Mali / PowerVR / SwiftShader
 * compatibility, and require zero external extensions.
 */
object ShaderProgramEs30 {

    // ─── 1. Sun-Frustum Shadow Depth Pass (with foliage alpha cutout) ───────────
    val SHADOW_VERT = """
        #version 300 es
        uniform mat4 uLightMvp;
        uniform float uTime;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec2 aUv;
        layout(location = 4) in vec2 aFlags;
        out vec2 vUv;
        void main() {
            vec3 p = aPos;
            float matId = aFlags.x;
            if (matId > 1.5 && matId < 2.5) {
                float topWeight = clamp(fract(p.y + 0.02), 0.14, 1.0);
                p.x += sin(uTime * 1.85 + p.x * 0.72 + p.z * 0.58) * 0.055 * topWeight;
            }
            vUv = aUv;
            gl_Position = uLightMvp * vec4(p, 1.0);
        }
    """.trimIndent()

    val SHADOW_FRAG = """
        #version 300 es
        precision mediump float;
        uniform sampler2D uTex;
        uniform float uAlphaCutout;
        in vec2 vUv;
        out vec4 fragColor;
        void main() {
            if (uAlphaCutout > 0.5) {
                if (texture(uTex, vUv).a < 0.35) discard;
            }
            fragColor = vec4(1.0);
        }
    """.trimIndent()

    // ─── 2. Cook-Torrance GGX PBR Terrain / Glass / Multi-Wave Water Pass ───────
    val TERRAIN_VERT = """
        #version 300 es
        uniform mat4 uMvp;
        uniform mat4 uLightMvp;
        uniform vec3 uCamPos;
        uniform float uTime;
        uniform float uPassMode;
        uniform float uWaterQuality;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec2 aUv;
        layout(location = 2) in vec3 aNormal;
        layout(location = 3) in float aLight;
        layout(location = 4) in vec2 aFlags;
        out vec2 vUv;
        out vec3 vNormal;
        out vec3 vWorldPos;
        out vec4 vLightSpacePos;
        out float vLight;
        out float vMat;
        out float vEmissive;
        out float vDist;
        out float vWaveHeight;
        void main() {
            vec3 p = aPos;
            float matId = aFlags.x;
            float waveH = 0.0;
            if (uPassMode > 1.5 && aNormal.y > 0.5) {
                if (uWaterQuality > 0.5) {
                    float w1 = sin(p.x * 0.85 + uTime * 2.1);
                    float w2 = cos(p.z * 0.78 + uTime * 1.7);
                    float w3 = sin((p.x + p.z) * 0.52 - uTime * 2.6) * 0.48;
                    waveH = (w1 + w2 + w3) * (0.028 + 0.018 * uWaterQuality);
                    p.y += waveH;
                }
            } else if (matId > 1.5 && matId < 2.5) {
                float topWeight = clamp(fract(p.y + 0.02), 0.14, 1.0);
                p.x += sin(uTime * 1.85 + p.x * 0.72 + p.z * 0.58) * 0.072 * topWeight;
                p.z += cos(uTime * 1.25 + p.z * 0.84 - p.x * 0.36) * 0.036 * topWeight;
            }
            vUv = aUv;
            vWorldPos = p;
            vNormal = aNormal;
            vLightSpacePos = uLightMvp * vec4(p, 1.0);
            vLight = aLight;
            vMat = matId;
            vEmissive = aFlags.y;
            vWaveHeight = waveH;
            vDist = length(p - uCamPos);
            gl_Position = uMvp * vec4(p, 1.0);
        }
    """.trimIndent()

    val TERRAIN_FRAG = """
        #version 300 es
        precision highp float;
        uniform sampler2D uTex;
        uniform sampler2D uNormalTex;
        uniform sampler2D uShadowMap;
        uniform vec3 uCamPos;
        uniform float uTime;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uFogColor;
        uniform vec3 uHorizonColor;
        uniform float uFogDensity;
        uniform float uAmbient;
        uniform float uPassMode;
        uniform float uUnderwater;
        uniform float uUseNormalMap;
        uniform float uUseShadows;
        uniform float uShadowTexelSize;
        uniform float uWaterQuality;
        uniform float uLightingLevel;
        uniform float uShadowLevel;
        uniform float uBloomStrength;
        uniform vec3 uPlayerLightPos;
        uniform float uPlayerLightStrength;
        uniform vec3 uWorldLightPos[4];
        uniform vec3 uWorldLightColor[4];
        uniform float uWorldLightRadius[4];
        in vec2 vUv;
        in vec3 vNormal;
        in vec3 vWorldPos;
        in vec4 vLightSpacePos;
        in float vLight;
        in float vMat;
        in float vEmissive;
        in float vDist;
        in float vWaveHeight;
        out vec4 fragColor;

        const float PI = 3.14159265;

        float distributionGGX(vec3 N, vec3 H, float roughness) {
            float a = roughness * roughness;
            float a2 = a * a;
            float NdotH = max(dot(N, H), 0.0);
            float denom = (NdotH * NdotH * (a2 - 1.0) + 1.0);
            return a2 / max(PI * denom * denom, 0.0001);
        }

        float geometrySchlickGGX(float NdotV, float roughness) {
            float r = (roughness + 1.0);
            float k = (r * r) / 8.0;
            return NdotV / max(NdotV * (1.0 - k) + k, 0.0001);
        }

        float geometrySmith(vec3 N, vec3 V, vec3 L, float roughness) {
            return geometrySchlickGGX(max(dot(N, V), 0.0), roughness) *
                   geometrySchlickGGX(max(dot(N, L), 0.0), roughness);
        }

        vec3 fresnelSchlick(float cosTheta, vec3 F0) {
            return F0 + (1.0 - F0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
        }

        float sampleShadowPCF(vec4 lightSpacePos, vec3 N, vec3 L) {
            if (uUseShadows < 0.5 || uShadowLevel < 0.5) return 1.0;
            vec3 proj = lightSpacePos.xyz / max(lightSpacePos.w, 0.0001);
            proj = proj * 0.5 + 0.5;
            if (proj.z > 0.999 || proj.x < 0.01 || proj.x > 0.99 || proj.y < 0.01 || proj.y > 0.99) {
                return 1.0;
            }
            float ndotl = max(dot(N, L), 0.0);
            float bias = max(0.0036 * (1.0 - ndotl), 0.0010);
            // Interleaved screen-space rotation prevents banding on soft shadow penumbras
            float rotAngle = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) * 6.283185;
            float cr = cos(rotAngle);
            float sr = sin(rotAngle);
            mat2 rot = mat2(cr, -sr, sr, cr);
            float spread = uShadowTexelSize * (uShadowLevel >= 2.5 ? 2.15 : 1.55);
            vec2 poisson[12];
            poisson[0] = vec2(-0.326, -0.406);
            poisson[1] = vec2(-0.840, -0.074);
            poisson[2] = vec2(-0.696,  0.457);
            poisson[3] = vec2(-0.203,  0.621);
            poisson[4] = vec2( 0.962, -0.195);
            poisson[5] = vec2( 0.473, -0.480);
            poisson[6] = vec2( 0.519,  0.767);
            poisson[7] = vec2( 0.185, -0.893);
            poisson[8] = vec2( 0.507,  0.064);
            poisson[9] = vec2( 0.896,  0.412);
            poisson[10] = vec2(-0.322, -0.933);
            poisson[11] = vec2(-0.792, -0.598);
            int taps = uShadowLevel >= 1.5 ? 12 : 4;
            float shadow = 0.0;
            for (int i = 0; i < 12; i++) {
                if (i >= taps) break;
                vec2 offs = (rot * poisson[i]) * spread;
                float depth = texture(uShadowMap, proj.xy + offs).r;
                shadow += (proj.z - bias > depth) ? 0.0 : 1.0;
            }
            shadow /= float(taps);
            float edge = max(abs(proj.x - 0.5), abs(proj.y - 0.5)) * 2.0;
            float fade = 1.0 - smoothstep(0.76, 0.98, edge);
            return mix(1.0, shadow, fade);
        }

        void main() {
            vec2 sampleUv = vUv;
            // Subtle animated vortex ripple inside glowing Portal Core blocks (emissive >= 0.96)
            if (vEmissive > 0.96) {
                sampleUv.x += sin(uTime * 3.8 + vWorldPos.y * 2.4) * 0.0022;
                sampleUv.y += cos(uTime * 3.2 + vWorldPos.x * 2.4 + vWorldPos.z * 2.4) * 0.0022;
            }
            vec4 tex = texture(uTex, sampleUv);
            if (tex.a < 0.16) discard;

            vec3 N = normalize(vNormal);
            // Screen-space derivative TBN normal mapping (crisp per-pixel relief without tangent VBO)
            if (uUseNormalMap > 0.5 && uPassMode < 0.5 && vDist < 46.0 && vMat < 2.5) {
                vec3 mapN = texture(uNormalTex, vUv).rgb * 2.0 - 1.0;
                float reliefFade = clamp(1.0 - vDist / 46.0, 0.0, 1.0) * 0.56;
                vec3 dp1 = dFdx(vWorldPos);
                vec3 dp2 = dFdy(vWorldPos);
                vec2 duv1 = dFdx(vUv);
                vec2 duv2 = dFdy(vUv);
                vec3 dp2perp = cross(dp2, N);
                vec3 dp1perp = cross(N, dp1);
                vec3 T = dp2perp * duv1.x + dp1perp * duv2.x;
                vec3 B = dp2perp * duv1.y + dp1perp * duv2.y;
                float invMax = inversesqrt(max(max(dot(T, T), dot(B, B)), 0.00001));
                N = normalize(N + (T * invMax * mapN.x + B * invMax * mapN.y) * reliefFade);
            }

            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(V + L);

            // Per-material PBR properties
            float roughness = 0.84;
            float metallic = 0.0;
            vec3 albedo = tex.rgb;
            float outAlpha = tex.a;

            if (vMat > 0.5 && vMat < 1.5) {
                // WOOD
                roughness = 0.68;
            } else if (vMat > 1.5 && vMat < 2.5) {
                // FOLIAGE
                roughness = 0.72;
            } else if (uPassMode > 0.5 && uPassMode < 1.5) {
                // GLASS & ICE
                roughness = 0.12;
                float fresnelG = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                albedo = mix(albedo, uHorizonColor * 1.28, fresnelG * 0.55);
                outAlpha = clamp(tex.a + fresnelG * 0.34, 0.22, 0.92);
            } else if (uPassMode > 1.5) {
                // V8 MULTI-OCTAVE REFLECTIVE WATER (sky/cloud mirror, golden sun shimmer, dual caustics, foam)
                roughness = 0.06 + (1.0 - min(uWaterQuality / 3.0, 1.0)) * 0.14;
                float r1x = cos(vWorldPos.x * 2.2 + uTime * 2.4) * 0.056;
                float r1z = sin(vWorldPos.z * 2.4 - uTime * 2.0) * 0.056;
                float r2x = sin((vWorldPos.x + vWorldPos.z) * 4.1 - uTime * 3.1) * 0.028;
                float r2z = cos((vWorldPos.x - vWorldPos.z) * 3.8 + uTime * 2.7) * 0.028;
                N = normalize(N + vec3(r1x + r2x, 0.0, r1z + r2z) * max(uWaterQuality, 0.45) * 0.62);
                H = normalize(V + L);
                float fresnelW = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                float cA = sin(vWorldPos.x * 3.2 + uTime * 2.4) * cos(vWorldPos.z * 3.1 - uTime * 2.0);
                float cB = sin((vWorldPos.x - vWorldPos.z) * 2.6 + uTime * 1.9);
                float caust = max(cA + cB * 0.45, 0.0);
                vec3 reflDir = reflect(-V, N);
                float reflSkyT = clamp(reflDir.y * 1.35, 0.0, 1.0);
                vec3 reflSky = mix(uHorizonColor * 1.24, uFogColor * 0.86, reflSkyT);
                // Soft reflected cloud wisp modulation
                float cWisp = smoothstep(0.35, 0.82, sin(reflDir.x * 4.0 + uTime * 0.12) * cos(reflDir.z * 4.2 - uTime * 0.08) * 0.5 + 0.5);
                reflSky = mix(reflSky, mix(vec3(1.0), uSunColor, 0.32), cWisp * 0.22 * (1.0 - reflSkyT * 0.5));
                // Crisp shimmering golden sun path across rippling water
                float sunGlint = pow(max(dot(reflDir, L), 0.0), 54.0) * 1.85;
                float sunBroad = pow(max(dot(reflDir, L), 0.0), 8.0) * 0.48;
                vec3 deepTint = vec3(0.02, 0.16, 0.36);
                vec3 shallowTint = vec3(0.12, 0.64, 0.86);
                albedo = mix(albedo, mix(deepTint, shallowTint, clamp(0.50 + vWaveHeight * 5.6, 0.0, 1.0)), 0.40);
                if (uWaterQuality > 1.0) {
                    albedo += vec3(0.10, 0.32, 0.40) * caust * 0.42;
                    float foam = smoothstep(0.042, 0.076, vWaveHeight);
                    albedo = mix(albedo, vec3(0.95, 0.99, 1.0), foam * 0.56);
                }
                albedo = mix(albedo, reflSky, clamp(fresnelW * (0.50 + 0.19 * uWaterQuality), 0.18, 0.86));
                albedo += uSunColor * (sunGlint + sunBroad);
                // Reflect nearby glowing world lights (Obsidian Portal magenta & torch amber) on ripples!
                if (uLightingLevel > 0.5) {
                    for (int ri = 0; ri < 4; ri++) {
                        float rr = uWorldLightRadius[ri];
                        if (rr > 0.1) {
                            vec3 toRl = uWorldLightPos[ri] - vWorldPos;
                            float rd = length(toRl);
                            if (rd < rr * 1.45) {
                                float ratt = clamp(1.0 - rd / (rr * 1.45), 0.0, 1.0);
                                vec3 rDir = normalize(vec3(toRl.x, abs(toRl.y) + 0.3, toRl.z));
                                float wSpec = pow(max(dot(reflDir, rDir), 0.0), 14.0);
                                albedo += uWorldLightColor[ri] * (ratt * (0.28 + wSpec * 1.45));
                            }
                        }
                    }
                }
                outAlpha = clamp(0.64 + fresnelW * 0.28, 0.56, 0.95);
            } else if (vMat > 4.5 && vMat < 5.5) {
                // CRYSTAL / OBSIDIAN / DIAMOND
                roughness = 0.18;
                metallic = 0.15;
            } else if (vMat > 5.5 && vMat < 6.5) {
                // METAL / GOLD / IRON
                roughness = 0.28;
                metallic = 0.85;
            }

            // Real Dynamic Shadow Map (3x3 PCF)
            float shadow = sampleShadowPCF(vLightSpacePos, N, L);
            float ndotl = max(dot(N, L), 0.0);
            float ndotv = max(dot(N, V), 0.001);

            // Cook-Torrance GGX Specular BRDF
            vec3 F0 = mix(vec3(0.04), albedo, metallic);
            float NDF = distributionGGX(N, H, roughness);
            float G = geometrySmith(N, V, L, roughness);
            vec3 F = fresnelSchlick(max(dot(H, V), 0.0), F0);
            vec3 spec = (NDF * G * F) / max(4.0 * ndotv * ndotl, 0.001);
            vec3 kD = (vec3(1.0) - F) * (1.0 - metallic);

            // Hemisphere GI bounce ambient (cool indigo-blue shadows vs warm sunlit sky) + baked AO * sky exposure
            float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 groundBounce = vec3(0.16, 0.21, 0.30);
            vec3 skyAmb = mix(groundBounce, uHorizonColor * 1.26, hemi) * uAmbient;
            float aoShade = mix(0.22, 1.0, vLight);
            float sunFactor = shadow * (0.35 + 0.65 * vLight);

            vec3 Lo = (kD * albedo / PI + spec) * uSunColor * ndotl * sunFactor * 2.15;
            // Subtle warm sunset wrap & foliage subsurface translucency
            if (vMat > 1.5 && vMat < 2.5) {
                float back = pow(max(dot(-V, L), 0.0), 2.2);
                Lo += albedo * uSunColor * back * 0.42 * vLight;
            }

            // Silhouette rim scattering facing sun
            float fresnelRim = pow(1.0 - ndotv, 3.2);
            vec3 rimScatter = uSunColor * fresnelRim * max(dot(-V, L), 0.0) * 0.24 * vLight * (uLightingLevel > 0.5 ? 1.0 : 0.0);

            // Multi-source Dynamic Point Lights (held torch + 4 world glowing blocks)
            vec3 localLight = vec3(0.0);
            if (uPlayerLightStrength > 0.01 && uLightingLevel > 0.5) {
                vec3 toP = uPlayerLightPos - vWorldPos;
                float ld = length(toP);
                if (ld < 15.0) {
                    float att = clamp(1.0 - ld / 15.0, 0.0, 1.0);
                    float pFace = clamp(dot(N, normalize(toP)) * 0.7 + 0.3, 0.25, 1.0);
                    float flick = 0.94 + 0.06 * sin(uTime * 11.5);
                    localLight += vec3(1.0, 0.74, 0.36) * (att * att * pFace * uPlayerLightStrength * flick * 1.15);
                }
            }
            if (uLightingLevel > 0.5) {
                for (int i = 0; i < 4; i++) {
                    float rad = uWorldLightRadius[i];
                    if (rad > 0.1) {
                        vec3 toL = uWorldLightPos[i] - vWorldPos;
                        float wd = length(toL);
                        if (wd < rad) {
                            float watt = clamp(1.0 - wd / rad, 0.0, 1.0);
                            float wFace = clamp(dot(N, normalize(toL)) * 0.65 + 0.35, 0.24, 1.0);
                            float wFlick = 0.92 + 0.08 * sin(uTime * 9.0 + float(i) * 2.1);
                            localLight += uWorldLightColor[i] * (watt * watt * wFace * wFlick * 1.24);
                        }
                    }
                }
            }

            vec3 ambientTerm = albedo * (skyAmb * 0.62 + localLight) * aoShade;
            vec3 litColor = ambientTerm + Lo + rimScatter;

            if (vEmissive > 0.15) {
                float boost = vEmissive > 0.96 ? (1.42 + uBloomStrength * 0.65) : (1.28 + uBloomStrength * 0.52);
                litColor = mix(litColor, albedo * boost, vEmissive);
            }

            if (uUnderwater > 0.5) {
                float uwCaust = max(sin(vWorldPos.x * 1.9 + uTime * 2.1) * cos(vWorldPos.z * 1.7 - uTime * 1.7), 0.0);
                litColor += vec3(0.08, 0.30, 0.42) * uwCaust * 0.40;
                litColor = mix(litColor, vec3(0.04, 0.25, 0.44), 0.36);
            }

            // Atmospheric perspective fog + soft valley mist (height-attenuated golden-hour depth)
            float heightMist = exp(-max(vWorldPos.y - 14.0, 0.0) * 0.085) * 0.18 * clamp(vDist / 48.0, 0.0, 1.0);
            float fog = clamp(1.0 - exp(-pow(vDist * uFogDensity, 2.0)) + heightMist, 0.0, 1.0);
            vec3 fogMix = mix(uHorizonColor, uFogColor, clamp(vDist / 110.0, 0.0, 1.0));
            vec3 col = mix(litColor, fogMix, fog);
            fragColor = vec4(clamp(col, 0.0, 1.0), outAlpha);
        }
    """.trimIndent()

    // ─── 3. Atmospheric Sky Dome with Volumetric God Rays & Moon Halo ───────────
    val SKY_VERT = """
        #version 300 es
        uniform mat4 uMvp;
        layout(location = 0) in vec3 aPos;
        out vec3 vDir;
        void main() {
            vDir = normalize(aPos);
            gl_Position = uMvp * vec4(aPos, 1.0);
        }
    """.trimIndent()

    val SKY_FRAG = """
        #version 300 es
        precision mediump float;
        uniform vec3 uZenithColor;
        uniform vec3 uHorizonColor;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uDayFactor;
        uniform float uTime;
        in vec3 vDir;
        out vec4 fragColor;
        void main() {
            vec3 d = normalize(vDir);
            vec3 s = normalize(uSunDir);
            float h = clamp(d.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 col = mix(uHorizonColor, uZenithColor, smoothstep(0.46, 0.96, h));

            float horizonGlow = pow(1.0 - abs(d.y), 5.5) * 0.24;
            col += mix(uHorizonColor, uSunColor, 0.45) * horizonGlow;

            float sunDot = max(dot(d, s), 0.0);
            float halo = pow(sunDot, 7.0) * 0.54 * (0.40 + 0.60 * uDayFactor);
            float disc = smoothstep(0.990, 0.9965, sunDot) * (0.60 + 0.40 * uDayFactor);

            vec3 perp = normalize(d - s * dot(d, s) + vec3(0.0001));
            float rayAngle = atan(perp.y, perp.x);
            float rayPat = 0.5 + 0.5 * sin(rayAngle * 8.0 + uTime * 0.22) * cos(rayAngle * 14.0 - uTime * 0.16);
            float godRays = pow(sunDot, 2.6) * rayPat * 0.34 * max(uDayFactor, 0.25);
            col += uSunColor * (halo + godRays + disc * 1.25);

            float moonDot = max(dot(d, -s), 0.0);
            float moonHalo = pow(moonDot, 20.0) * 0.28 * (1.0 - uDayFactor);
            float moonDisc = smoothstep(0.994, 0.997, moonDot) * (1.0 - uDayFactor) * 0.88;
            col += vec3(0.72, 0.86, 1.0) * (moonHalo + moonDisc);

            fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
        }
    """.trimIndent()

    // ─── 4. Lighting-Reactive Solid Models (Characters, Faces, Shadows, Drops) ──
    val SOLID_VERT = """
        #version 300 es
        uniform mat4 uMvp;
        uniform vec3 uCamPos;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec4 aColor;
        out vec4 vColor;
        out float vDist;
        void main() {
            vColor = aColor;
            vDist = length(aPos - uCamPos);
            gl_Position = uMvp * vec4(aPos, 1.0);
        }
    """.trimIndent()

    val SOLID_FRAG = """
        #version 300 es
        precision mediump float;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uUseFog;
        uniform float uTintFlash;
        uniform vec3 uLightTint;
        in vec4 vColor;
        in float vDist;
        out vec4 fragColor;
        void main() {
            vec3 col = vColor.rgb * uLightTint;
            col = mix(col, vec3(1.0, 0.22, 0.22), uTintFlash);
            if (uUseFog > 0.5) {
                float fog = 1.0 - exp(-pow(vDist * uFogDensity, 2.0));
                col = mix(col, uFogColor, clamp(fog, 0.0, 1.0));
            }
            fragColor = vec4(col, vColor.a);
        }
    """.trimIndent()

    // ─── 5. Fullscreen Post-Processing (Bloom + Radial God Rays + FXAA + ACES) ──
    val POST_VERT = """
        #version 300 es
        layout(location = 0) in vec2 aPos;
        layout(location = 1) in vec2 aUv;
        out vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = vec4(aPos, 0.0, 1.0);
        }
    """.trimIndent()

    val POST_FRAG = """
        #version 300 es
        precision highp float;
        uniform sampler2D uSceneTex;
        uniform vec2 uTexelSize;
        uniform vec2 uSunScreenPos;
        uniform float uSunVisible;
        uniform float uExposure;
        uniform float uBloomStrength;
        uniform float uEnableFxaa;
        uniform float uVignetteStrength;
        in vec2 vUv;
        out vec4 fragColor;

        vec3 acesToneMap(vec3 x) {
            return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
        }

        float luma(vec3 c) {
            return dot(c, vec3(0.299, 0.587, 0.114));
        }

        vec3 sampleScene(vec2 uv) {
            vec3 base = texture(uSceneTex, uv).rgb;
            if (uEnableFxaa < 0.5) return base;
            // Fast 4-tap adaptive edge smoothing (mobile FXAA approximation)
            vec3 n = texture(uSceneTex, uv + vec2(0.0, uTexelSize.y)).rgb;
            vec3 s = texture(uSceneTex, uv - vec2(0.0, uTexelSize.y)).rgb;
            vec3 e = texture(uSceneTex, uv + vec2(uTexelSize.x, 0.0)).rgb;
            vec3 w = texture(uSceneTex, uv - vec2(uTexelSize.x, 0.0)).rgb;
            float lC = luma(base);
            float lMax = max(lC, max(max(luma(n), luma(s)), max(luma(e), luma(w))));
            float lMin = min(lC, min(min(luma(n), luma(s)), min(luma(e), luma(w))));
            float contrast = lMax - lMin;
            if (contrast > 0.08) {
                vec3 avg = (n + s + e + w) * 0.25;
                return mix(base, avg, clamp((contrast - 0.08) * 2.2, 0.0, 0.45));
            }
            return base;
        }

        void main() {
            vec3 col = sampleScene(vUv);

            // Real Screen-Space Bright-Pass Bloom (12-tap dual-ring + diagonal halo)
            if (uBloomStrength > 0.01) {
                vec3 bloom = vec3(0.0);
                float r1 = 2.8;
                float r2 = 6.2;
                vec2 dirs[6];
                dirs[0] = vec2(1.0, 0.0);
                dirs[1] = vec2(-1.0, 0.0);
                dirs[2] = vec2(0.0, 1.0);
                dirs[3] = vec2(0.0, -1.0);
                dirs[4] = vec2(0.707, 0.707);
                dirs[5] = vec2(-0.707, -0.707);
                for (int i = 0; i < 6; i++) {
                    vec3 s1 = texture(uSceneTex, vUv + dirs[i] * uTexelSize * r1).rgb;
                    vec3 s2 = texture(uSceneTex, vUv + dirs[i] * uTexelSize * r2).rgb;
                    bloom += max(s1 - vec3(0.56), vec3(0.0));
                    bloom += max(s2 - vec3(0.64), vec3(0.0)) * 0.72;
                }
                col += (bloom * (1.0 / 11.0)) * uBloomStrength * 1.05;
            }

            // Screen-space radial volumetric God Rays toward the sun
            if (uSunVisible > 0.05) {
                vec2 delta = (vUv - uSunScreenPos) * (1.0 / 8.0) * 0.88;
                vec2 coord = vUv;
                float weight = 0.25 * uSunVisible;
                vec3 shaft = vec3(0.0);
                for (int i = 0; i < 8; i++) {
                    coord -= delta;
                    vec3 sc = texture(uSceneTex, clamp(coord, 0.002, 0.998)).rgb;
                    shaft += max(sc - vec3(0.60), vec3(0.0)) * weight;
                    weight *= 0.83;
                }
                col += shaft * vec3(1.0, 0.92, 0.76) * 0.36;
            }

            // Dynamic Exposure + ACES Filmic Tone Mapping + Warm/Cool Color Balance + Crisp Saturation
            vec3 exposed = col * uExposure;
            vec3 mapped = acesToneMap(exposed * 1.16);
            float lum = luma(mapped);
            mapped = mix(mapped * vec3(0.95, 1.01, 1.06), mapped * vec3(1.04, 1.01, 0.96), smoothstep(0.2, 0.8, lum));
            mapped = mix(vec3(lum), mapped, 1.10);
            col = mix(exposed, mapped, 0.66);

            // Subtle cinematic edge vignette
            vec2 centered = vUv - 0.5;
            float vig = 1.0 - dot(centered, centered) * uVignetteStrength;
            col *= clamp(vig, 0.58, 1.0);

            fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
        }
    """.trimIndent()
}
