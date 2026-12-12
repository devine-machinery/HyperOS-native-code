# HyperOS Native Code

Independent reverse-engineering research and experimental Android SDK by **Devine Machinery**, developed with AI assistance from ChatGPT.

Studies Xiaomi HyperOS native architecture, Flutter/Dart AOT, Rust runtime, SurfaceFlinger integration, device capability gates, multimedia and atmospheric rendering. Not affiliated with Xiaomi.

## SDK: Devine Soft Glass

Standalone AGSL renderer (Android 13+) with shared CPU blur fallback (Android 8+). This is an independently authored visual analogue, **not Xiaomi's proprietary Impeller HyperMaterial implementation**.

Features: shared downscaled backdrop, refraction, chromatic dispersion, tint, saturation, rim light, bloom approximation, press response.

### Integrate (Kotlin DSL)

```sh
git clone https://github.com/devine-machinery/HyperOS-native-code.git
```

In your project's `settings.gradle.kts` (adjust the path to your checkout):

```kotlin
include(":glass")
project(":glass").projectDir = file("HyperOS-native-code/glass")
```

In app/build.gradle.kts:
```kotlin
dependencies {
    implementation(project(":glass"))
}
```

Build with JDK 17, Android SDK 35, Gradle 8.9 and AGP 8.7.3:
```sh
gradle :glass:assembleRelease
```

Or copy glass/build/outputs/aar/glass-release.aar to app/libs:
```kotlin
implementation(files("libs/glass-release.aar"))
```

### Usage (Kotlin / AndroidView / miuix)

```kotlin
import devine.hyper.glass.GlassHost
import devine.hyper.glass.GlassPanel
import devine.hyper.glass.GlassStyle

val host = GlassHost(context)
host.scene().addView(backgroundView, FrameLayout.LayoutParams(-1, -1))
val panel = GlassPanel(context)
panel.setStyle(GlassStyle.softLight().withOptics(18f, 8f, .7f, .28f, .8f))
host.overlay().addView(panel, FrameLayout.LayoutParams(-1, 180).apply {
    gravity = Gravity.BOTTOM
})
panel.addView(TextView(context).apply { text = "Soft Glass" })
host.refresh()
```

Use AndroidView in Compose to host this View hierarchy. Keep glass panels in overlay(), not scene(). The example height is pixels; convert dp in production. On dynamic backgrounds call refresh() or setLiveRefresh(true, 24). CPU mode provides simplified fixed blur; hardware surfaces, DRM and other apps' windows are not captured. Android runtime compatibility is unverified.

## Research scope

Launcher .311/.338/.1029, DeviceLevel V2, SurfaceFlinger, Joyose, SecurityCore, Weather 18.0.1.5, Gallery 5.4.3.12 and native Flutter/HyperSurface ABI. Reconstructed pseudocode is not original vendor source. Addresses are build-specific. Static analysis is not proof of device behavior.

Original proprietary APKs, native binaries, model weights and extracted assets are not redistributed. Use your own firmware copies for reproducibility. No claim of official SDK compatibility, and no license is asserted over Xiaomi code.
