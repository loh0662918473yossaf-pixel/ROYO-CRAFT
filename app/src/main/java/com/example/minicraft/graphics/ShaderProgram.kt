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
         * OpenGL ES 2.0 / GLSL ES 1.00 Material Terrain Shader.
         * Supports:
         * - Separate passes: uPassMode 0 = opaque + flora, 1 = glass/ice (no waves!), 2 = water
         * - Wind-swaying foliage (materialClass == 2.0)
         * - Multi-wave Gerstner-like water displacement, animated caustics, Fresnel & shoreline boost
         * - Procedural Sobel normal relief perturbation (uUseNormalMap)
         * - Distinct per-material Blinn-Phong specular (stone vs wood vs crystal vs metal vs glass vs water)
         * - Dynamic directional sun/moon lighting + sky/ground hemisphere ambient + player held torch point light
         * - Soft shadow darkening, ACES-inspired color grading, subtle emissive bloom lift, underwater caustics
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
                        float w3 = sin((p.x + p.z) * 0.52 - uTime * 2.6) * 0.45;
                        waveH = (w1 + w2 + w3) * (0.025 + 0.015 * uWaterQuality);
                        p.y += waveH;
                    }
                    vUv = aUv;
                } else if (matId > 1.5 && matId < 2.5) {
                    // Foliage & cross-plants sway gracefully in the wind
                    float topWeight = clamp(fract(p.y + 0.02), 0.15, 1.0);
                    float gust = sin(uTime * 1.9 + p.x * 0.7 + p.z * 0.55) * 0.065 * topWeight;
                    float sway = cos(uTime * 1.3 + p.z * 0.8 - p.x * 0.35) * 0.032 * topWeight;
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
            uniform vec3 uPlayerLightPos;
            uniform float uPlayerLightStrength;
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
                // Procedural relief perturbation on nearby solid surfaces when enabled
                if (uUseNormalMap > 0.5 && uPassMode < 0.5 && vDist < 34.0 && vMat < 2.5) {
                    vec3 mapN = texture2D(uNormalTex, uv).rgb * 2.0 - 1.0;
                    float reliefFade = clamp(1.0 - vDist / 34.0, 0.0, 1.0) * 0.42;
                    vec3 T = abs(N.y) > 0.8 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
                    vec3 B = normalize(cross(N, T));
                    T = normalize(cross(B, N));
                    N = normalize(N + (T * mapN.x + B * mapN.y) * reliefFade);
                }

                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 L = normalize(uSunDir);
                float ndotl = max(dot(N, L), 0.0);

                // Hemisphere sky/ground ambient + baked AO * sky exposure
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 skyAmb = mix(vec3(0.28, 0.30, 0.36), uHorizonColor * 1.15, hemi) * uAmbient;
                float aoShade = mix(0.26, 1.0, vLight);
                float shadowTerm = uShadowLevel > 0.5 ? mix(0.55, 1.0, ndotl * (0.65 + 0.35 * vLight)) : (0.72 + 0.28 * ndotl);

                // Dynamic local player-held torch / lantern light in dark caves
                vec3 localLight = vec3(0.0);
                if (uPlayerLightStrength > 0.01 && uLightingLevel > 0.5) {
                    float ld = length(vWorldPos - uPlayerLightPos);
                    float att = clamp(1.0 - ld / 13.5, 0.0, 1.0);
                    localLight = vec3(1.0, 0.72, 0.34) * (att * att * uPlayerLightStrength * 0.92);
                }

                vec3 diffuseLight = (skyAmb * 0.58 + uSunColor * shadowTerm * 0.76) * aoShade + localLight;

                // Per-material specular & optical properties
                float specPower = 12.0;
                float specStrength = 0.0;
                vec3 baseColor = tex.rgb;
                float outAlpha = tex.a;

                if (vMat > 0.5 && vMat < 1.5) {
                    // WOOD: warm soft satin grain
                    specPower = 16.0; specStrength = 0.08;
                } else if (vMat > 1.5 && vMat < 2.5) {
                    // FOLIAGE: subtle warm translucency when backlit
                    float back = max(dot(-V, L), 0.0);
                    diffuseLight += uSunColor * back * 0.24 * vLight;
                    specStrength = 0.03;
                } else if (uPassMode > 0.5 && uPassMode < 1.5) {
                    // GLASS & ICE: crisp reflection, zero wave distortion!
                    specPower = 48.0; specStrength = 0.55;
                    float fresnelG = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                    baseColor = mix(baseColor, uHorizonColor * 1.15, fresnelG * 0.45);
                    outAlpha = clamp(tex.a + fresnelG * 0.28, 0.22, 0.88);
                } else if (uPassMode > 1.5) {
                    // WATER: Fresnel sky reflection, caustic shimmer, wave crest foam
                    specPower = 64.0; specStrength = 0.42 + 0.16 * uWaterQuality;
                    float fresnelW = pow(1.0 - max(dot(N, V), 0.0), 3.2);
                    float caust = sin(vWorldPos.x * 2.8 + uTime * 2.2) * cos(vWorldPos.z * 2.8 - uTime * 1.9);
                    vec3 deepTint = vec3(0.05, 0.28, 0.52);
                    vec3 shallowTint = vec3(0.18, 0.62, 0.82);
                    baseColor = mix(baseColor, mix(deepTint, shallowTint, clamp(0.55 + vWaveHeight * 5.0, 0.0, 1.0)), 0.36);
                    if (uWaterQuality > 1.5) {
                        baseColor += vec3(0.12, 0.26, 0.30) * max(caust, 0.0) * 0.45;
                        // Subtle crest foam highlight
                        float foam = smoothstep(0.042, 0.075, vWaveHeight);
                        baseColor = mix(baseColor, vec3(0.90, 0.96, 1.0), foam * 0.42);
                    }
                    baseColor = mix(baseColor, uHorizonColor * 1.18, fresnelW * (0.28 + 0.14 * uWaterQuality));
                    outAlpha = clamp(0.64 + fresnelW * 0.26, 0.58, 0.90);
                } else if (vMat > 4.5 && vMat < 5.5) {
                    // CRYSTAL / OBSIDIAN / DIAMOND
                    specPower = 64.0; specStrength = 0.55;
                } else if (vMat > 5.5 && vMat < 6.5) {
                    // METAL / GOLD / IRON
                    specPower = 36.0; specStrength = 0.48;
                }

                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), specPower) * specStrength * max(vLight, 0.18) * (uLightingLevel > 0.5 ? 1.0 : 0.45);
                vec3 litColor = baseColor * mix(diffuseLight, vec3(1.12), vEmissive) + uSunColor * spec;

                // Selective emissive bloom lift (torches, lava, diamond, boss altar, glow mushroom)
                if (uBloomStrength > 0.01 && vEmissive > 0.2) {
                    litColor += baseColor * vEmissive * uBloomStrength * 0.38;
                }

                // Underwater volumetric caustic tint
                if (uUnderwater > 0.5) {
                    float uwCaust = max(sin(vWorldPos.x * 1.8 + uTime * 2.1) * cos(vWorldPos.z * 1.6 - uTime * 1.7), 0.0);
                    litColor += vec3(0.08, 0.28, 0.36) * uwCaust * 0.35;
                    litColor = mix(litColor, vec3(0.04, 0.26, 0.44), 0.36);
                }

                // Color grading & soft atmospheric fog
                litColor = mix(litColor, acesToneMap(litColor * 1.08), 0.45);
                float fog = 1.0 - exp(-pow(vDist * uFogDensity, 2.0));
                vec3 fogMix = mix(uHorizonColor, uFogColor, clamp(vDist / 110.0, 0.0, 1.0));
                vec3 col = mix(litColor, fogMix, clamp(fog, 0.0, 1.0));
                gl_FragColor = vec4(col, outAlpha);
            }
        """

        // Atmospheric Sky Dome Shader (smooth zenith -> horizon -> sunset scattering + sun/moon glow halo)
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
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                float h = clamp(d.y * 0.5 + 0.5, 0.0, 1.0);
                float skyMix = smoothstep(0.45, 0.96, h);
                vec3 col = mix(uHorizonColor, uZenithColor, skyMix);
                // Sun atmospheric halo glow
                float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
                float halo = pow(sunDot, 10.0) * 0.38 * (0.35 + 0.65 * uDayFactor);
                float disc = smoothstep(0.992, 0.997, sunDot) * (0.5 + 0.5 * uDayFactor);
                col += uSunColor * (halo + disc * 0.95);
                // Subtle cool moon glow opposite sun at night
                float moonDot = max(dot(d, normalize(-uSunDir)), 0.0);
                float moonGlow = pow(moonDot, 22.0) * 0.25 * (1.0 - uDayFactor);
                col += vec3(0.72, 0.85, 1.0) * moonGlow;
                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """

        // Solid color shader for entities, player, held tool, batched particles, clouds, wireframe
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
            varying vec4 vColor;
            varying float vDist;
            void main() {
                vec3 col = mix(vColor.rgb, vec3(1.0, 0.22, 0.22), uTintFlash);
                if (uUseFog > 0.5) {
                    float fog = 1.0 - exp(-pow(vDist * uFogDensity, 2.0));
                    col = mix(col, uFogColor, clamp(fog, 0.0, 1.0));
                }
                gl_FragColor = vec4(col, vColor.a);
            }
        """
    }
}
