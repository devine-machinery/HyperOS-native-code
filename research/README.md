# HyperOS reverse-engineering research

Devine Machinery / ChatGPT-assisted research. All reconstructions are independent semantic sketches, not original Xiaomi source or usable private ABI declarations.

## Scope
- [HyperMaterial](hypermaterial/README.md): 60 correctly resolved shader records, FFI V1–V7, uniform layouts, original press-light and FP32-adapted two-pass optical validation.
- [CIT 2.0.5](cit/README.md): battery SOH, UFS lifetime, optical zoom diagnostics and device-specific test configuration.
- Launcher 8.01.03.311, .338 and .1029: gesture velocity, transition tokens, parallel springs, dock and monochrome gates, SurfaceFlinger integration.
- DeviceLevel V2: property 1 Low / 2 Mid / 3 High / 4 Ultra; actual runtime values must be checked on the device.
- Joyose 2.5.46 and SecurityCore 4.4.6.1: target FPS selection, dynamic performance, MiWLC, desktop and dock gates.
- Weather 18.0.1.5-R: MajesticGL, atmosphere, renderScale, frame timing.
- Gallery 5.4.3.12: HDR, media, HEIF, surface integration.
- Native ABI: Flutter interface table (79 vs 80 slots), HyperSurface callback lifecycle, runtime JAR stub.

Original APKs, SOs, model weights, proprietary assets and complete vendor disassembly dumps are intentionally not included in this public repository. Analysis tools operate on your own copies. Paths in historical tools reflect the original research workspace (/mnt/data, /tmp/hl, /tmp/jresearch, /tmp/launchdiff); adapt or create these paths before running. Tools are exploratory, not production decompilers. Addresses are ELF virtual addresses or DEX file offsets, not runtime addresses. Direct B/BL analysis does not recover inlined/indirect calls. No device performance claims are validated.

Tools require Python 3, GNU binutils (nm, readelf, strings, objcopy), LLVM objdump, NumPy for selected scripts; launcher export uses libLLVM.so.19.1. Use trusted firmware copies only. ADB scripts are read-only; review logs before sharing.
