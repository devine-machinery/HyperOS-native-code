# Devine Hardware Lab 0.1 Alpha

Read-only diagnostic application by Devine Machinery, AI-assisted by ChatGPT.
Tabs: Overview (public device, RAM, thermal status and native ABI), Battery (BatteryManager and CIT model calculator), Hardware (UFS, camera IDs and focal lengths, sensor inventory, display nodes and readable CPU frequencies), Glass (Devine Glass AGSL/CPU backend and original Xiaomi shader probes).

Build: `gradle :hardwarelab:assembleDebug`.
Original shaders are NOT bundled. Select a user-owned system libhyper_os_flutter.so from the researched build, or try reading the installed file. Probe verifies exact shader SHA-256 hashes, runs mi_ltc_v2 unchanged, then tests original mi_glass_sdf + mi_glass_v13_f16 with synthetic backdrop and reflected uniform offsets. If original FP16 extensions are absent or compilation fails, it adapts shader arithmetic to FP32, reports that explicitly and tests pixel response to IOR. Android device runtime has not been tested. Full Impeller/Vulkan integration is not implemented. UI cards still use independent Devine Glass. No root, internet, calibration writes or execution of the ELF.
