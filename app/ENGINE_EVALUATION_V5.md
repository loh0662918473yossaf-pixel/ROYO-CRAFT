# ROYO CRAFT ™ — Engineering Engine Evaluation & V5 Migration Report

## 1. Current Project Diagnosis (Before V5)
- **Platform:** Native Android (Kotlin + Jetpack Compose + Room v4 + UDP/TCP LAN Sockets), `minSdk = 24`, `compileSdk = 37`, built by Gradle (`./gradlew`).
- **Previous Renderer:** Native **OpenGL ES 2.0** (`GLSL ES 1.00`) inside `GLSurfaceView`.
- **Root Graphical & Architectural Bottlenecks:**
  1. **No Dynamic Shadow Mapping:** No offscreen depth FBO — shadows relied purely on vertex AO + sky exposure + flat wrap diffuse.
  2. **No Post-Processing Pipeline:** No offscreen scene FBO — no real screen-space Bloom, radial God Rays, FXAA smoothing, or full-scene ACES grading.
  3. **No GPU VBOs (`glGenBuffers`):** Chunk meshes streamed vertex arrays from CPU `FloatBuffer` on every draw call.
  4. **Limited GLSL ES 1.00 Shading:** No screen-space derivatives (`dFdx`/`dFdy`) for crisp per-pixel tangent normal relief, no true Cook-Torrance GGX PBR BRDF, and lower precision limits.

## 2. Full Comparison of Candidate Engines (8 Candidates + Native ES 3.0)

| Engine / Tech | Graphics Quality | Mobile Perf | Lighting & Shadows | Shaders | Water | Animation & Physics | Android Support | Maintenance & Buildability Here | Verdict |
|---|---|---|---|---|---|---|---|---|---|
| **Three.js** | High | Medium (WebView) | Good (ShadowMap) | GLSL/TSL | Good | JS libraries | Via WebView bridge | Poor fit (heavy JS↔Kotlin bridge, breaks direct LAN/Room) | Rejected |
| **Babylon.js** | High | Medium (WebView) | Good (CSM/PBR) | GLSL/WGSL | Strong | Built-in | Via WebView bridge | Poor fit (same WebView/bridge/GC penalties) | Rejected |
| **PlayCanvas** | High | Medium (WebView) | Good | GLSL | Good | Built-in | Via WebView bridge | Poor fit (editor-centric, WebView overhead) | Rejected |
| **WebGL 2.0** | Good | Medium (WebView) | Manual FBO | GLSL ES 3.00 | Manual | Manual | Via WebView | Worse than native GLES 3.0 on the exact same GPU | Rejected |
| **WebGPU** | Very High | Inconsistent | Compute/Modern | WGSL | Modern | Manual | Fragmented in WebView | Unreliable on Android WebViews & emulators | Rejected |
| **Godot Engine** | Very High | High (Native) | Strong (SDFGI/CSM) | Godot Shading | Very Good | Built-in rigs/physics | Native APK | **Not buildable in this Gradle/Kotlin environment** | Blocked by toolchain |
| **Unity** | AAA-Capable | High (Native) | Strong (URP/HDRP) | HLSL/ShaderGraph | Excellent | Mecanim/PhysX | Native APK | **Not buildable in this Gradle/Kotlin environment** | Blocked by toolchain |
| **Unreal Engine** | AAA | Heavy on midrange | Lumen/VSM | HLSL/Materials | Excellent | ControlRig/Chaos | Heavy APK | **Not buildable in this Gradle/Kotlin environment** | Blocked by toolchain |
| **Native OpenGL ES 3.0 (V5)** | **High (PBR + Shadows + PostFX)** | **Highest (Zero Bridge)** | **Real Depth FBO + 3×3 PCF** | **GLSL ES 3.00 + GGX** | **Fresnel + Caustics + Foam** | **Direct Kotlin rigs/physics** | **~99% (minSdk 24+)** | **100% Native Gradle/Kotlin, zero APK bloat** | **SELECTED** |

## 3. Autonomous Engineering Decision
- **Selected Architecture:** **Dual-Backend Native Graphics Engine (`OpenGL ES 3.0` primary + preserved `OpenGL ES 2.0` legacy fallback)**.
- **Why not rewrite in WebView (Three.js/Babylon.js/PlayCanvas/WebGPU)?** Wrapping a native Kotlin/Room/LAN voxel game inside a browser engine introduces double memory overhead, GC stutters, touch latency, and broken socket performance while delivering *worse* speed than direct native GLSL ES 3.00 on the same GPU.
- **Why not Unity/Godot/Unreal?** Those engines require external editors/compilers that do not exist inside this Android Gradle container; pretending to migrate would produce a non-building project.
- **Why Native OpenGL ES 3.0 + VBOs + FBO Shadow Map + FBO Post-Processing?** It unlocks real dynamic sun shadows, true Cook-Torrance GGX PBR shading, screen-space derivative normal mapping, persistent GPU VRAM chunk buffers, and real fullscreen Bloom + radial God Rays + FXAA + ACES grading while keeping **100%** of worlds, Room v4 saves, SHA-256 backups, LAN multiplayer, Arabic/English UI, and articulated 3D characters intact.

## 4. Backup & Migration Map
- **Preserved Legacy Fallback (Backup):**
  - `ShaderProgram.kt` (GLSL ES 1.00 shaders remain intact and automatically used if ES 3.0 context creation or shader linking fails on an older device or software emulator).
  - All core gameplay (`GameEngine`, `VoxelWorld`, `EntityManager`, `PlayerController`, `CraftingSystem`, `ProgressionSystem`), persistence (`GameDatabase` v4, `WorldRepository`), multiplayer (`LanMultiplayerManager`), and Compose UI remain 100% unchanged and reused directly.
- **New V5 Native Graphics Modules:**
  - `ShaderProgramEs30.kt` — GLSL ES 3.00 shaders (Shadow Depth, GGX PBR Terrain with 3×3 PCF Shadows & `dFdx`/`dFdy` relief, Volumetric Sky Dome, Lighting-Reactive Solid Models, Fullscreen Post-Processing with Bloom, Radial God Rays, FXAA-like smoothing, ACES tone mapping, Vignette).
  - `GpuBuffers.kt` — Persistent GPU VBO cache (`ChunkGpuBuffers`), offscreen `ShadowMapPass` depth FBO, and offscreen `PostProcessPipeline` color FBO with safe framebuffer completeness checks.
  - `MiniCraftRenderer.kt` — Dual-backend runtime orchestration (prefers ES 3.0 PBR+Shadows+PostFX pipeline, safely falls back to ES 2.0 on older GPUs or link errors).

## 5. Honest Capabilities & Constraints
- **Real GPU Features Implemented (V5 ES 3.0):** Persistent VRAM chunk VBOs, real 1024/2048 sun-frustum Depth Shadow Map with 3×3 PCF soft filtering, Cook-Torrance GGX PBR BRDF, `dFdx`/`dFdy` normal-map relief, 4 dynamic world lights + held torch, offscreen Post-Processing FBO (bright-pass Bloom, radial sun shafts, ACES tone mapping, optional FXAA smoothing), separate opaque/glass/water passes, and preserved ES 2.0 fallback.
- **Not Claimed (Honest Limits):** No Hardware Ray Tracing, no Cascaded Shadow Maps (single adaptive sun shadow frustum), no skeletal BlendShape facial mesh rigging (articulated blinking/expressive voxel faces are used), and no fabricated real-device FPS benchmarks.
