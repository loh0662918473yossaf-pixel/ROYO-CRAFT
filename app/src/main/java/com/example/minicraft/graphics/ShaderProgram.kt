package com.example.minicraft.graphics

import android.opengl.GLES20
import android.util.Log

class ShaderProgram(vertexSrc: String, fragmentSrc: String, label: String = "Shader") {
    val programId: Int
    val compileError: String?

    init {
        val (vs, vsErr) = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc, "$label:VS")
        val (fs, fsErr) = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc, "$label:FS")
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        val linkErr = if (linkStatus[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(programId)
            Log.e("MiniCraftGL", "$label link error: $info")
            info
        } else null

        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        compileError = listOfNotNull(vsErr, fsErr, linkErr).joinToString(" | ").ifBlank { null }
    }

    fun use() = GLES20.glUseProgram(programId)
    fun attr(name: String): Int = GLES20.glGetAttribLocation(programId, name)
    fun unif(name: String): Int = GLES20.glGetUniformLocation(programId, name)

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    private fun compileShader(type: Int, src: String, tag: String): Pair<Int, String?> {
        val id = GLES20.glCreateShader(type)
        GLES20.glShaderSource(id, src)
        GLES20.glCompileShader(id)
        val status = IntArray(1)
        GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, status, 0)
        val err = if (status[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(id)
            Log.e("MiniCraftGL", "$tag compile error: $info")
            info
        } else null
        return id to err
    }

    companion object {
        /**
         * OpenGL ES 2.0 / GLSL ES 1.00 — ROYO CRAFT ™ v4.0.0 Visual Revolution Terrain Shader.
         * Real GPU features implemented inside ES 2.0 budget:
         * - Multi-source dynamic lighting: up to 4 world point lights (torches, lava, altars,
         *   enchant tables, glow mushrooms) PLUS the player's held light source!
         * - Separate render passes: 0 = opaque/flora, 1 = crisp glass/ice, 2 = multi-wave water
         * - Hemisphere GI bounce approximation + AO/sky exposure + warm sunset rim scattering
         * - Dynamic exposure adaptation between bright daylight valleys and dark subterranean caves
         * - Procedural Sobel tangent-space normal relief perturbation
         * - Distinct per-material PBR-inspired Blinn-Phong specular response
         * - Subtle emissive bloom lift + ACES-inspired filmic tone mapping + color grading
         */
        const val TERRAIN_VERT = """
            uniform mat4 uMvp;
            uniform vec3 uCamPos;
            uniform float uTime;
            uniform float uPassMode;
            uniform float uWaterQuality;
            attribute vec3 aPos;
            attribute vec2 aUv;
            attribute vec3 aNormal;
            attribute float aLight;
            attribute vec2 aFlags;
            varying vec2 vUv;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying float vLight;
            varying float vMat;
            varying float vEmissive;
            varying float vDist;
            varying float vWaveHeight;
            void main() {
                vec3 p = aPos;
                float matId = aFlags.x;
                float waveH = 0.0;
                if (uPassMode > 1.5 && aNormal.y > 0.5) {
                    if (uWaterQuality > 0.5) {
                        float w1 = sin(p.x * 0.85 + uTime * 2.1);
                        float w2 = cos(p.z * 0.78 + uTime * 1.7);
                        float w3 = sin((p.x + p.z) * 0.52 - uTime * 2.6) * 0.48;
                        waveH = (w1 + w2 + w3) * (0.026 + 0.016 * uWaterQuality);
                        p.y += waveH;
                    }
                    vUv = aUv;
                } else if (matId > 1.5 && matId < 2.5) {
                    // Foliage & botanical cross-plants sway organically in gusts
                    float topWeight = clamp(fract(p.y + 0.02), 0.14, 1.0);
                    float gust = sin(uTime * 1.85 + p.x * 0.72 + p.z * 0.58) * 0.072 * topWeight;
                    float sway = cos(uTime * 1.25 + p.z * 0.84 - p.x * 0.36) * 0.036 * topWeight;
                    p.x += gust;
                    p.z += sway;
                    vUv = aUv;
                } else {
                    vUv = aUv;
                }
                vWorldPos = p;
                vNormal = aNormal;
                vLight = aLight;
                vMat = matId;
                vEmissive = aFlags.y;
                vWaveHeight = waveH;
                vDist = length(p - uCamPos);
                gl_Position = uMvp * vec4(p, 1.0);
            }
        """

        const val TERRAIN_FRAG = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform sampler2D uNormalTex;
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
            uniform float uWaterQuality;
            uniform float uLightingLevel;
            uniform float uShadowLevel;
            uniform float uBloomStrength;
            uniform float uExposure;
            uniform vec3 uPlayerLightPos;
            uniform float uPlayerLightStrength;
            uniform vec3 uWorldLightPos[4];
            uniform vec3 uWorldLightColor[4];
            uniform float uWorldLightRadius[4];
            varying vec2 vUv;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying float vLight;
            varying float vMat;
            varying float vEmissive;
            varying float vDist;
            varying float vWaveHeight;

            vec3 acesToneMap(vec3 x) {
                return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
            }

            void main() {
                vec2 uv = vUv;
                vec4 tex = texture2D(uTex, uv);
                if (tex.a < 0.16) discard;

                vec3 N = normalize(vNormal);
                // Procedural relief perturbation on nearby solid surfaces
                if (uUseNormalMap > 0.5 && uPassMode < 0.5 && vDist < 38.0 && vMat < 2.5) {
                    vec3 mapN = texture2D(uNormalTex, uv).rgb * 2.0 - 1.0;
                    float reliefFade = clamp(1.0 - vDist / 38.0, 0.0, 1.0) * 0.48;
                    vec3 T = abs(N.y) > 0.8 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
                    vec3 B = normalize(cross(N, T));
                    T = normalize(cross(B, N));
                    N = normalize(N + (T * mapN.x + B * mapN.y) * reliefFade);
                }

                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 L = normalize(uSunDir);
                float ndotl = max(dot(N, L), 0.0);
                // Soft wrapped diffuse for GI bounce approximation
                float wrapDiff = clamp((dot(N, L) + 0.35) / 1.35, 0.0, 1.0);

                // Sky/ground hemisphere ambient bounce + baked AO * sky exposure
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 bounceGround = vec3(0.24, 0.28, 0.26);
                vec3 skyAmb = mix(bounceGround, uHorizonColor * 1.24, hemi) * uAmbient;
                float aoShade = mix(0.22, 1.0, vLight);
                float shadowTerm = uShadowLevel > 0.5
                    ? mix(0.46, 1.06, wrapDiff * (0.62 + 0.38 * vLight))
                    : (0.72 + 0.28 * ndotl);

                // Subtle golden rim scatter along silhouettes facing the sun
                float fresnelRim = pow(1.0 - max(dot(N, V), 0.0), 3.2);
                vec3 rimScatter = uSunColor * fresnelRim * max(dot(-V, L), 0.0) * 0.22 * vLight * (uLightingLevel > 0.5 ? 1.0 : 0.0);

                // Dynamic local player-held light source (torch, lava, altar, diamond)
                vec3 localLight = vec3(0.0);
                if (uPlayerLightStrength > 0.01 && uLightingLevel > 0.5) {
                    vec3 toP = uPlayerLightPos - vWorldPos;
                    float ld = length(toP);
                    float att = clamp(1.0 - ld / 14.5, 0.0, 1.0);
                    float pFace = clamp(dot(N, normalize(toP)) * 0.65 + 0.35, 0.25, 1.0);
                    float flicker = 0.94 + 0.06 * sin(uTime * 11.5);
                    localLight += vec3(1.0, 0.74, 0.36) * (att * att * pFace * uPlayerLightStrength * flicker * 1.05);
                }

                // Multi-source placed world lights (up to 4 torches, lava pools, altars, glow mushrooms)
                if (uLightingLevel > 0.5) {
                    for (int i = 0; i < 4; i++) {
                        float rad = uWorldLightRadius[i];
                        if (rad > 0.1) {
                            vec3 toL = uWorldLightPos[i] - vWorldPos;
                            float wd = length(toL);
                            if (wd < rad) {
                                float watt = clamp(1.0 - wd / rad, 0.0, 1.0);
                                float wFace = clamp(dot(N, normalize(toL)) * 0.6 + 0.4, 0.22, 1.0);
                                float wFlicker = 0.92 + 0.08 * sin(uTime * 9.0 + float(i) * 2.1);
                                localLight += uWorldLightColor[i] * (watt * watt * wFace * wFlicker * 1.12);
                            }
                        }
                    }
                }

                vec3 diffuseLight = (skyAmb * 0.56 + uSunColor * shadowTerm * 0.78) * aoShade + localLight + rimScatter;

                // Distinct per-material PBR-inspired specular & optical properties
                float specPower = 12.0;
                float specStrength = 0.0;
                vec3 baseColor = tex.rgb;
                float outAlpha = tex.a;

                if (vMat > 0.5 && vMat < 1.5) {
                    // WOOD: warm satin fibrous sheen
                    specPower = 18.0; specStrength = 0.10;
                } else if (vMat > 1.5 && vMat < 2.5) {
                    // FOLIAGE: soft backlit subsurface translucency
                    float back = max(dot(-V, L), 0.0);
                    diffuseLight += uSunColor * back * 0.28 * vLight;
                    specPower = 8.0; specStrength = 0.05;
                } else if (uPassMode > 0.5 && uPassMode < 1.5) {
                    // GLASS & ICE: crisp optical Fresnel reflection, zero waves
                    specPower = 64.0; specStrength = 0.68;
                    float fresnelG = pow(1.0 - max(dot(N, V), 0.0), 2.8);
                    baseColor = mix(baseColor, uHorizonColor * 1.25, fresnelG * 0.52);
                    outAlpha = clamp(tex.a + fresnelG * 0.30, 0.22, 0.90);
                } else if (uPassMode > 1.5) {
                    // WATER: Fresnel sky reflection, animated caustics, foam wave crests
                    specPower = 72.0; specStrength = 0.48 + 0.18 * uWaterQuality;
                    float fresnelW = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                    float caust = sin(vWorldPos.x * 2.9 + uTime * 2.3) * cos(vWorldPos.z * 2.9 - uTime * 1.9);
                    vec3 deepTint = vec3(0.04, 0.24, 0.48);
                    vec3 shallowTint = vec3(0.16, 0.68, 0.88);
                    baseColor = mix(baseColor, mix(deepTint, shallowTint, clamp(0.55 + vWaveHeight * 5.2, 0.0, 1.0)), 0.38);
                    if (uWaterQuality > 1.5) {
                        baseColor += vec3(0.12, 0.28, 0.34) * max(caust, 0.0) * 0.50;
                        float foam = smoothstep(0.042, 0.075, vWaveHeight);
                        baseColor = mix(baseColor, vec3(0.92, 0.97, 1.0), foam * 0.48);
                    }
                    baseColor = mix(baseColor, uHorizonColor * 1.24, fresnelW * (0.30 + 0.15 * uWaterQuality));
                    outAlpha = clamp(0.64 + fresnelW * 0.26, 0.58, 0.92);
                } else if (vMat > 4.5 && vMat < 5.5) {
                    // CRYSTAL / OBSIDIAN / DIAMOND
                    specPower = 72.0; specStrength = 0.64;
                } else if (vMat > 5.5 && vMat < 6.5) {
                    // METAL / GOLD / IRON
                    specPower = 42.0; specStrength = 0.58;
                }

                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), specPower) * specStrength * max(vLight, 0.18) * (uLightingLevel > 0.5 ? 1.0 : 0.45);
                vec3 litColor = baseColor * mix(diffuseLight, vec3(1.16), vEmissive) + uSunColor * spec;

                // Selective emissive bloom halo lift
                if (uBloomStrength > 0.01 && vEmissive > 0.15) {
                    litColor += baseColor * vEmissive * uBloomStrength * 0.48;
                }

                // Underwater volumetric caustic tint
                if (uUnderwater > 0.5) {
                    float uwCaust = max(sin(vWorldPos.x * 1.9 + uTime * 2.1) * cos(vWorldPos.z * 1.7 - uTime * 1.7), 0.0);
                    litColor += vec3(0.08, 0.30, 0.40) * uwCaust * 0.38;
                    litColor = mix(litColor, vec3(0.04, 0.26, 0.44), 0.36);
                }

                // Dynamic Exposure + ACES filmic tone mapping + warm/cool cinematic color grading
                vec3 exposed = litColor * uExposure;
                vec3 graded = acesToneMap(exposed * 1.12);
                // Slight emerald-cyan shadow depth + warm sunlight highlights
                graded = mix(graded, graded * vec3(0.95, 1.01, 1.05), (1.0 - hemi) * 0.16);
                litColor = mix(exposed, graded, 0.55);

                // Atmospheric perspective fog blended with horizon scattering
                float fog = 1.0 - exp(-pow(vDist * uFogDensity, 2.0));
                vec3 fogMix = mix(uHorizonColor, uFogColor, clamp(vDist / 105.0, 0.0, 1.0));
                vec3 col = mix(litColor, fogMix, clamp(fog, 0.0, 1.0));
                gl_FragColor = vec4(col, outAlpha);
            }
        """

        // Atmospheric Sky Dome Shader with Volumetric Sun Shafts (God Rays) & Moon Halo
        const val SKY_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            varying vec3 vDir;
            void main() {
                vDir = normalize(aPos);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        const val SKY_FRAG = """
            precision mediump float;
            uniform vec3 uZenithColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uDayFactor;
            uniform float uTime;
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                vec3 s = normalize(uSunDir);
                float h = clamp(d.y * 0.5 + 0.5, 0.0, 1.0);
                float skyMix = smoothstep(0.46, 0.96, h);
                vec3 col = mix(uHorizonColor, uZenithColor, skyMix);

                // Subtle horizon band scattering
                float horizonGlow = pow(1.0 - abs(d.y), 6.0) * 0.22;
                col += mix(uHorizonColor, uSunColor, 0.45) * horizonGlow;

                // Sun atmospheric halo + crisp solar disc
                float sunDot = max(dot(d, s), 0.0);
                float halo = pow(sunDot, 9.0) * 0.44 * (0.35 + 0.65 * uDayFactor);
                float disc = smoothstep(0.992, 0.997, sunDot) * (0.55 + 0.45 * uDayFactor);

                // Volumetric God Rays radiating from the sun across the sky dome
                vec3 perp = normalize(d - s * dot(d, s) + vec3(0.0001));
                float rayAngle = atan(perp.y, perp.x);
                float rayPattern = 0.5 + 0.5 * sin(rayAngle * 7.0 + uTime * 0.25) * cos(rayAngle * 13.0 - uTime * 0.18);
                float godRays = pow(sunDot, 3.2) * rayPattern * 0.24 * uDayFactor;

                col += uSunColor * (halo + godRays + disc * 1.05);

                // Cool moon scattering opposite sun at night
                float moonDot = max(dot(d, -s), 0.0);
                float moonHalo = pow(moonDot, 20.0) * 0.28 * (1.0 - uDayFactor);
                float moonDisc = smoothstep(0.994, 0.997, moonDot) * (1.0 - uDayFactor) * 0.85;
                col += vec3(0.72, 0.86, 1.0) * (moonHalo + moonDisc);

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """

        // Solid color shader for articulated characters, faces, shadows, clouds, particles & tools
        const val SOLID_VERT = """
            uniform mat4 uMvp;
            uniform vec3 uCamPos;
            attribute vec3 aPos;
            attribute vec4 aColor;
            varying vec4 vColor;
            varying float vDist;
            void main() {
                vColor = aColor;
                vDist = length(aPos - uCamPos);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        const val SOLID_FRAG = """
            precision mediump float;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uUseFog;
            uniform float uTintFlash;
            uniform vec3 uLightTint;
            varying vec4 vColor;
            varying float vDist;
            void main() {
                vec3 col = vColor.rgb * uLightTint;
                col = mix(col, vec3(1.0, 0.22, 0.22), uTintFlash);
                if (uUseFog > 0.5) {
                    float fog = 1.0 - exp(-pow(vDist * uFogDensity, 2.0));
                    col = mix(col, uFogColor, clamp(fog, 0.0, 1.0));
                }
                gl_FragColor = vec4(col, vColor.a);
            }
        """
    }
}
