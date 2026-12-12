# Xiaomi CIT 2.0.5

Devine Machinery / ChatGPT-assisted independent static research.

APK com.miui.cit, SHA-256 f4dcf13626f692f4f623594d81af592df1819ea7df8ec97243dde3e9806f99e3. 4,724,114 bytes, 459 ZIP entries, 1,854 DEX classes, 12,360 methods with code_item, 469 CIT classes. 189 activities, 46 permissions. Shared UID android.uid.system. This version uses DEX, not the new Flutter/Rust runtime.

## Evidence map

| Area | DEX code_item offset / evidence |
| --- | --- |
| Battery SOH | getUiSohShow 0x114bf4 |
| Battery capacity weighting | getBatteryFg1CapacityWeight 0x114b20 |
| Charge node interface | getMiChargerNodeVal 0x1793a0 |
| First integer parser | parseFirstInt 0x114de0 |
| UFS life estimate | getLifeEstString 0x115fb4 |
| Camera optical zoom | onCaptureCompleted 0x138530 |
| Pressure diagnostics | AirTightnessCheck, sensor type 6 |

SOH: if parsed soh_new exists, use positive value or -1. Otherwise use ui_soh. Dual if battery_num or slave_authentic is "1"; single if either is "0"; dual takes precedence. Weight FG1 = round(100*C1/(C1+C2))/100; return truncated weighted sum. The SDK adds stricter validation for abnormal inputs. No claim that normal apps can read miui.util.IMiCharge.

UFS: codes 1..10 are ten-percent used-life intervals; 11 means exceeded; others unknown. Both prefixed and bare codes are parsed as hex. Separate A/B estimates are not exact health percentages.

Camera: private tags com.xiaomi.cameraid.role.cameraId and com.xiaomi.optical.zoom.opticalZoomCurrentRatio; observed abs error <0.02 and 3000 ms window. Does not prove continuous optical zoom support on any particular model.

Default config product=umi, 57 main, 21 auxiliary, 15 automated test entries. ODM paths /odm/etc/cit_choose_config.json and /odm/etc/cit_param_config.json. Device-specific dada config not available in the APK. Pressure tests do not certify IP68. CitSoftLightCheckActivity is a physical LED test, unrelated to graphics. Exported provider checks caller UID and method; no permission bypass.

## Reproduce locally

```bash
python research/cit/inspect_apk.py CIT_2.0.5.apk --output /tmp/cit-local
```

Uses existing partial DEX parser. Generates class/method lists, CIT disassembly and references from your own APK; no original vendor dumps or binaries in this repository. No calibration or factory-mode commands. See hardware module for standalone APIs. Static analysis only, not a device test.
