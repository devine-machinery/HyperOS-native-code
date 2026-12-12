# HyperOS Native Code

**Created by [Devine Machinery](https://github.com/devine-machinery), with AI-assisted research and development by ChatGPT (OpenAI).**

Independent HyperOS 4 reverse engineering and an experimental Android graphics SDK. Not an official Xiaomi project.

## Devine Hyper SDK · v0.1.0-alpha

| Module | Function |
| --- | --- |
| glass | AGSL Soft Glass analogue, shared backdrop, CPU fallback |
| platform | ELF64/AArch64 inspection and native ABI diagnostics |
| weather | EGL renderer, user-supplied Xiaomi atmospheric shaders, WeatherProvider client |
| hardware | Read-only CIT-derived battery SOH, UFS life estimates and device probes |
| hardwarelab | Glass-styled read-only hardware diagnostics app, original Xiaomi shader probes |
| demo | Glass Lab Android application |
| research | Reconstructed functions, analysis scripts and technical notes |
| tests | JVM and optional Mesa EGL shader tests |

Soft Glass is an independently authored AGSL approximation, not the original proprietary Xiaomi Impeller HyperMaterial backend. Android runtime compatibility and native weather access remain experimental. No root required for the implemented SDK.

## Integration

Clone:
```bash
git clone https://github.com/devine-machinery/HyperOS-native-code.git
```

Copy the desired module directories into your Android project, or include their checkout paths in settings.gradle.kts:

```kotlin
include(":glass", ":platform", ":weather", ":hardware")
project(":glass").projectDir = file("HyperOS-native-code/glass")
project(":platform").projectDir = file("HyperOS-native-code/platform")
project(":weather").projectDir = file("HyperOS-native-code/weather")
project(":hardware").projectDir = file("HyperOS-native-code/hardware")
```

Adjust paths to the actual checkout. In app/build.gradle.kts:

```kotlin
dependencies {
    implementation(project(":glass"))
    // Optional:
    implementation(project(":platform"))
    implementation(project(":weather"))
    implementation(project(":hardware"))
}
```

Requirements: Android API 26+, compileSdk 35, JDK 17; this project uses Gradle 8.9 and Android Gradle Plugin 8.7.3. GPU glass uses Android 13+ RuntimeShader. On earlier Android versions the fallback is CPU blur.

### Build AAR and demo

```bash
gradle :glass:assembleRelease :platform:assembleRelease :weather:assembleRelease :hardware:assembleRelease :demo:assembleDebug :hardwarelab:assembleDebug
```

Download the successful workflow artifact from [Actions](https://github.com/devine-machinery/HyperOS-native-code/actions). Or copy the generated AAR files from each module's build/outputs/aar/ into your app/libs directory.

```kotlin
dependencies {
    implementation(files("libs/glass-release.aar"))
    // implementation(files("libs/platform-release.aar"))
    // implementation(files("libs/weather-release.aar"))
    // implementation(files("libs/hardware-release.aar"))
}
```

No Maven or JitPack publication yet; do not use invented artifact coordinates.

### Soft Glass in Android / Compose / miuix

```kotlin
import devine.hyper.glass.GlassHost
import devine.hyper.glass.GlassPanel
import devine.hyper.glass.GlassStyle
import android.widget.FrameLayout
import android.widget.TextView
import android.view.Gravity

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

Attach host to your view hierarchy or return it from AndroidView in Compose. Height 180 is pixels; convert dp in production. Keep panels in overlay(), not scene(). For changing backgrounds call refresh() or setLiveRefresh(true, 24). CPU mode offers simplified fixed blur. SurfaceView content, protected buffers and other apps' windows are not captured.

### Platform diagnostics

```kotlin
import devine.hyper.platform.HyperPlatform
val report = HyperPlatform.report()
```

Static inspection only, not a call to private Xiaomi API. Run off the UI thread.

### Weather

```kotlin
import devine.hyper.weather.WeatherShaders
import devine.hyper.weather.WeatherData
import devine.hyper.weather.SkyRenderer

WeatherShaders.importInstalled(context)
val weather = WeatherData.read(context, "Минск")
```

Run file and provider I/O on a worker thread. Supply a valid Android Surface to SkyRenderer.open(surface, width, height), call draw(mode, humidityFraction, elevation) on the same rendering thread and close() at teardown. Import verifies exact shader hashes; unsupported versions are rejected. Provider schema and access can differ by firmware. Full native MajesticGL is not integrated.

### Hardware diagnostics

See [Hardware SDK](hardware/README.md) for SOH calculation, UFS life codes and read-only diagnostic nodes. No privilege escalation or writes; device access may be restricted. The module does not obtain privileged battery health values automatically.

## Devine Hardware Lab

See [hardwarelab](hardwarelab/README.md). Build with `gradle :hardwarelab:assembleDebug`. Includes four tabs, battery telemetry, CIT-derived SOH calculator, UFS, sensor/camera/display diagnostics, native ABI and original Xiaomi press-light and two-pass optical shader tests using a local firmware library. UI uses Devine Glass; full original HyperMaterial is not yet integrated.

## Research

[HyperMaterial shader research](research/hypermaterial/README.md) includes local extraction tools and reproducible original press-light EGL test and SPIR-V uniform reflection. The optical experiment uses the original shader algorithms with FP32 adaptation where necessary.

See [research](research/README.md): Launcher .311/.338/.1029, SurfaceFlinger client transitions, DeviceLevel V2, Joyose, SecurityCore, Gallery, Weather, Flutter ABI, HyperSurface and CIT 2.0.5. Rust, Dart, C++, Java pseudocode and Python tools are provided. Reconstructed functions are not original Xiaomi source and are not a drop-in replacement. See per-module limitations.

## Tests

```bash
bash tests/run-host-tests.sh
bash tests/run-hardware-tests.sh
python3 tests/test-glass-glsl-proxy.py
```

Second command requires Mesa/EGL. A translated GLSL test is not a real Android AGSL test. GitHub CI builds AAR/APK; check actual workflow status.

## Third-party rights

Original Xiaomi APKs, proprietary native binaries, extracted shader assets, neural model weights and complete disassembly dumps are not redistributed. Analysis tools operate on your own copies. Xiaomi/HyperOS are third-party trademarks. No redistribution license for Xiaomi code is claimed. No open-source license for this SDK has been selected by its owner yet.

Author: Devine Machinery. AI-assisted implementation and research: ChatGPT.
