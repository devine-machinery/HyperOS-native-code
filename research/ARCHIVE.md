# Complete research archive

Devine Machinery / ChatGPT-assisted research. The complete local bundle is named `Devine_HyperOS_Complete_Research.zip`. It is not a GitHub release or a recovered copy of Xiaomi's original source tree.

| Archive | Files | ZIP bytes |
|---|---:|---:|
| HyperLauncher_Animation_Analysis.zip | 11 | 5206786 |
| HyperLauncher_SurfaceFlinger_DeviceLevelV2.zip | 72 | 16626439 |
| Devine_Joyose_SecurityCore_Research.zip | 184 | 16367930 |
| HyperOS_Weather_18.0.1.5_Research.zip | 129 | 2615057 |
| HyperGallery_5.4.3.12_Research.zip | 76 | 2333067 |
| HyperOS_Native_ABI_Research.zip | 23 | 1761267 |
| DevineHyperSDK_v0.1-alpha.zip | 41 | 48110 |
| DevineWeatherWallpaper_v0.1-alpha.zip | 41 | 1973321 |

The SurfaceFlinger archive also contains a duplicate nested copy of the Animation Analysis ZIP. The import tool checks the SHA-256 of every archive against the original bundle, preserves paths, and creates a per-file SHA-256 manifest.

From the repository root, using Python 3:

```bash
python research/import_research.py /path/to/Devine_HyperOS_Complete_Research.zip
```

This imports 77 authored/reconstructed source and documentation files from the original archives. The historical SDK copies are snapshots, not replacements for the maintained modules.

For local analysis including full available DEX/ARM64 listings, symbol tables, references and selected metadata:

```bash
python research/import_research.py /path/to/Devine_HyperOS_Complete_Research.zip --output research/local-archive-full --include-derived
```

Tested on the actual bundle: 318 files, 322998900 bytes, excluding the generated manifest. The importer skips proprietary binaries, shader assets, weights and duplicate archives. Neither mode downloads, executes, commits or publishes anything. Local archives are not automatically tracked by Git. Review copyright and other rights before redistributing any vendor-derived material; research intent alone does not establish a redistribution license.

The full bundle retains original extracted assets for local analysis. The GitHub repository contains independently written tools, selected reconstructions and the SDK, not all vendor disassembly dumps. No claim is made to original Xiaomi Java, Dart, Rust or C++ source, and the static reconstructions may be incomplete.
