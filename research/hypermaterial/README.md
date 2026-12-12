# HyperMaterial / Soft Light Glass research
Devine Machinery, AI-assisted by ChatGPT.

Input: system libhyper_os_flutter.so, SHA-256 77a3901d9df41d0d7db41a09250ea1627052225bf8661d0c992d4d668cc15e2b.
This is static binary analysis, not an official SDK. No proprietary shader or binary is redistributed.

## New evidence
The ELF .rodata contains packed shader records with GLSL ES 100, GLSL ES 300 and SPIR-V 1.3. The local extractor recovers 18 records (six per representation) for archive labels texture_fill_glass, mi_glass_sdf, mi_glass_v13_f16_legacy and mi_glass_v13_f16. Labels alone do not prove the actual vertex/fragment pairing; multiple distinct vertex records share the last label. The complete shader archive schema is not yet recovered.

| Shader evidence (file offset, not virtual address) | Bytes |
|---|---:|
| texture_fill_glass fragment GLSL 300 ES 0x3502a0 | 1999 |
| mi_glass_sdf vertex GLSL 300 ES 0x35a49c | 304 |
| mi_glass_sdf fragment GLSL 300 ES 0x35a5f4 | 22560 |
| mi_glass_v13_f16_legacy fragment GLSL 300 ES 0x35fe44 | 20986 |
| mi_glass_v13_f16 vertex GLSL 300 ES 0x365068 | 532 |
| mi_glass_v13_f16 vertex GLSL 300 ES 0x3652a4 | 700 |
| texture_fill_glass fragment SPIR-V 0x502f28 | 3860 |
| mi_glass_sdf fragment SPIR-V 0x50d720 | 25400 |
| mi_glass_v13_f16_legacy fragment SPIR-V 0x513a88 | 22816 |

The large SDF-labelled fragment declares uSdfTex, uMaskTex, uRefractTex and uBgColorTex. The legacy fragment declares the first three. Parameters include uGeoPxSize, uShapeEdgePx, uShapeThicknessPx, uRefractIOR, uReflectionStrength, uDirectionalLightIntensity, uGlassColor, colorSpaceConvertMode and transfer matrices. The shader requires GL_AMD_gpu_shader_half_float or GL_NV_gpu_shader5 in its GLES representation. Mesa in the analysis environment exposed neither. This does not imply the Vulkan implementation is unsupported on Xiaomi 15.

## Native FFI
The local Tonic FFI dispatchers (ELF VAs) have the following argument counts, excluding DartWrappable receiver:
initGlass 0xe93b84 (6), V2 0xe93f28 (33), V3 0xe94770 (43), V4 0xe950b8 (44), V5 0xe95a14 (45), V6 0xe9683c (47), V7 0xe971ec (50).
DlGlassImageFilter::size 0x7f056c returns 320. type 0x7f1290 returns 10. shared 0x7f1298 allocates 344 bytes (including shared ownership storage) and deep copies owned ranges. Not a trivially constructible struct or standalone C API. Do not call offsets directly.

## Verified original press light pass
On Linux Mesa, unchanged fragment bytes at 0x3502a0 compiled and linked with our fullscreen vertex shader. UBO reported 80 bytes; pixel output changed with the light-strength parameter. See test_press_gl.py for reproducible test. This is actual vendor shader execution, but NOT full HyperMaterial or proof of Android GPU compatibility. The Hardware Lab can run the same pass with locally imported bytes and validate pixel response.

## Reproduce
```bash
python research/hypermaterial/extract_glass.py libhyper_os_flutter.so /tmp/hyper-glass
python research/hypermaterial/test_press_gl.py /tmp/hyper-glass/texture_fill_glass.fragment.300_es.3502a0.glsl
```

Local requirements: Python 3; libEGL/Mesa for the second command. The extractor is scoped to the researched record layout and does not parse a complete FlatBuffers schema. It validates GLSL prefix and SPIR-V instruction boundaries; it is not spirv-val. Keep extracted files local unless you have redistribution rights.

Next: recover SDF texture generation/encoding, FP16 Vulkan resource bindings and complete uniform packing, then establish a supported host for the full optical pass. The current Android UI uses the independent Devine Glass backend.
