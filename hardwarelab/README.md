# Devine Hardware Lab 0.1 Alpha

Read-only diagnostic application by Devine Machinery, AI-assisted by ChatGPT.
Tabs: Overview (public device, RAM, thermal status and native ABI), Battery (BatteryManager and CIT model calculator), Hardware (UFS, camera IDs and focal lengths, sensor inventory, display nodes and readable CPU frequencies), Glass (Devine Glass AGSL/CPU backend and original Xiaomi press-light shader probe).

Build: `gradle :hardwarelab:assembleDebug`.
The original shader is NOT bundled. Select a user-owned system libhyper_os_flutter.so from the researched build, or try reading the installed file. The probe reads 1999 bytes at file offset 0x3502a0, verifies their SHA-256, compiles the original fragment shader, supplies a custom vertex shader and test UBO, and checks whether output changes. It never executes the ELF or invokes private C++ methods. Full original HyperMaterial rendering remains unimplemented. Battery SOH is not automatically measured; hidden hardware nodes can be absent or blocked. No internet permission, root, factory mode, or writes.
