# HyperOS Native Code

Independent reverse-engineering research and experimental Android SDK by **Devine Machinery**, developed with AI assistance from ChatGPT.

This project studies Xiaomi HyperOS native architecture, Flutter/Dart AOT, Rust runtime, SurfaceFlinger integration, device capability gates, multimedia and atmospheric rendering. It is not affiliated with Xiaomi.

## SDK

Devine Hyper SDK 0.1 alpha provides a standalone Soft Glass implementation (AGSL on Android 13+, CPU fallback on Android 8+). This is an independently authored visual analogue, **not Xiaomi's proprietary Impeller HyperMaterial implementation**.

## Integration

Clone the repository and include the glass module in your Android project's `settings.gradle.kts`:

```kotlin
include(":glass")
project(":glass").projectDir = file("path/to/HyperOS-native-code/glass")
```

In `app/build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":glass"))
}
```

Build with JDK 17, Android SDK 35, Gradle 8.9:
```sh
gradle :glass:assembleRelease
```

The AAR can be copied into `app/libs` and integrated with `implementation(files("libs/glass-release.aar"))`.

## Research scope

Launcher .311/.338/.1029, DeviceLevel V2, SurfaceFlinger, Joyose, SecurityCore, Weather 18.0.1.5, Gallery 5.4.3.12 and native Flutter/HyperSurface ABI. Reconstructed pseudocode is not original vendor source. Addresses are build-specific. Static analysis is not proof of device behavior.

Original proprietary APKs, native binaries, model weights and extracted assets are not redistributed. Use your own firmware copies for reproducibility. No claim of official SDK compatibility, and no license is asserted over Xiaomi code.
