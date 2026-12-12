# HyperMaterial / Soft Light Glass research
Devine Machinery, AI-assisted by ChatGPT.

Input: system libhyper_os_flutter.so, SHA-256 77a3901d9df41d0d7db41a09250ea1627052225bf8661d0c992d4d668cc15e2b.
Static analysis and isolated rendering experiments, not an official SDK. No proprietary shader or binary is redistributed.

## Corrected shader archive mapping
The initial name-adjacency heuristic was incorrect: the FlatBuffers record name reference points to the string after the byte vector. The corrected extractor follows vtable field references and validates SPIR-V entry-point execution models. It recovers 60 shader records, 20 each in GLSL ES 100, GLSL ES 300 and SPIR-V 1.3, including glass, LTC, blur and bloom.

| Actual fragment shader | GLSL ES 300 file offset | Bytes | SPIR-V file offset |
|---|---:|---:|---:|
| mi_glass_sdf | 0x355f08 | 17773 | 0x5091f8 |
| mi_glass_v13_f16 | 0x35fe44 | 20986 | 0x513a88 |
| mi_glass_v13_f16_legacy | 0x35a5f4 | 22560 | 0x50d720 |
| mi_ltc_v2 | 0x3502a0 | 1999 | 0x502f28 |
| texture_fill_glass | 0x343f28 | 49993 | 0x4f7034 |

SDF generator emits signed distances and a normal pair into an RGBA texture. The normal optical shader samples SDF, mask and refraction textures; the legacy variant additionally samples a background-color texture. Exact uniform offsets recovered from SPIR-V OpMemberDecorate. GLSL names correlated by declaration order. Fragment UBO binding 64, set 0; normal optical 38 members, sampled resources bindings 65–67; legacy optical 50 members, sampled resources bindings 65–68. Do not infer descriptor name mapping solely from binding number. The SDF UBO has three members at offsets 0,16,28 (32-byte layout). The optical UBO has a 368-byte std140 allocation in the host test. FP16 shader capability 9 and shader capability 1 in the SDF and optical SPIR-V. The GLES representation requires AMD or NV FP16 extensions, not advertised in our Mesa environment. Vulkan native execution not tested.

## Native FFI
Local Tonic FFI dispatchers (ELF VAs), argument count excluding DartWrappable receiver:
initGlass 0xe93b84 (6), V2 0xe93f28 (33), V3 0xe94770 (43), V4 0xe950b8 (44), V5 0xe95a14 (45), V6 0xe9683c (47), V7 0xe971ec (50).
DlGlassImageFilter::size 0x7f056c returns 320. type 0x7f1290 returns 10. shared 0x7f1298 allocates 344 bytes (including shared ownership storage) and deep copies owned ranges. Not a trivially constructible struct or standalone C API. Do not call offsets directly.

## Verified host experiments
Unmodified mi_ltc_v2 fragment compiled/linked/rendered with custom fullscreen vertex shader and 80-byte UBO. Pixel output changes with light strength.
Two-pass SDF + mi_glass_v13_f16: original GLSL arithmetic was adapted from FP16 to FP32, not exact original execution. Custom fullscreen vertex, RGBA16F SDF target, synthetic backdrop/white mask, test uniforms. On Linux Mesa the signed SDF range was -14.0 to 10.890625; 23,872 / 24,576 pixels had nonzero alpha; 6,567 pixels changed when IOR was adjusted from 1.05 to 1.7. This establishes that the two extracted shader algorithms can be hosted outside Flutter. It does NOT establish original Xiaomi presets, exact full material or performance. Hardware Lab has a corresponding experimental device probe, preferring native FP16 where advertised and reporting FP32 adaptation otherwise.

## Reproduce
```bash
python research/hypermaterial/extract_glass.py libhyper_os_flutter.so /tmp/hyper-glass
python research/hypermaterial/reflect_uniforms.py /tmp/hyper-glass
python research/hypermaterial/test_press_gl.py /tmp/hyper-glass/mi_ltc_v2.fragment.300_es.3502a0.glsl
```
The original firmware is user-supplied. Keep extracted vendor code local unless redistribution rights are established. The extractor is scoped to the researched record layout; not a full FlatBuffers or SPIR-V validator. See Hardware Lab for Android two-pass source. Full Impeller integration and original native Vulkan rendering remain open research. UI cards still use independent Devine Glass.
