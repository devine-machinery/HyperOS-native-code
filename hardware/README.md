# Devine Hardware SDK

Based on the CIT 2.0.5 static research. Add `include(":hardware")` in settings.gradle.kts and `implementation(project(":hardware"))` in the app module. Or build `gradle :hardware:assembleRelease` and use the generated AAR.

```kotlin
import devine.hyper.hardware.BatteryHealth
import devine.hyper.hardware.StorageHealth
import devine.hyper.hardware.HardwareInspector

val soh = BatteryHealth.calculate(null, 96, 92, "1", "1", 3000f, 2000f)
// Synthetic example: 94; not the phone's battery health.
val life = StorageHealth.decodeHex("0x02")
// RANGE, 10–20% used life, not precise remaining health.
val report = HardwareInspector.read(HardwareInspector.Node.UFS_HEALTH)
if (report.status == HardwareInspector.Status.OK) {
    // Parse descriptor locally for the actual firmware format.
}
```

All file I/O must run on a worker thread. Nodes may be blocked by Android SELinux or absent. No root requests, writes, hidden HAL access or device calibration. Raw descriptor text may contain device identifiers; do not upload without reviewing. The SOH function calculates from supplied values; it does not read privileged fuel-gauge values itself. UFS A/B decoding takes explicit hexadecimal codes, not a guessed descriptor layout. API 26+. No device test yet.
