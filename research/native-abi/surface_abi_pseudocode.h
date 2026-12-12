// RECONSTRUCTION ONLY — NOT a usable ABI header. Return type inferred from x0=0.
#include <stdint.h>
// AArch64: x0,x1,w2,w3,x4,s0,s1 respectively.
// x4 points to a moved C++ ownership object, NOT an arbitrary C callback.
// DO NOT invoke without verifying C++ ABI and ownership.
struct OpaqueOwnedCallback;
struct ANativeWindow;
// Semantic signature; actual parameter order for floats is not recoverable from registers alone.
uintptr_t createOnlineSurfaceViewWithPosition(uint64_t ui_token, uint64_t surface_id,
    uint32_t width, uint32_t height, OpaqueOwnedCallback* callback_indirect,
    float x, float y);
// Observed C++ symbol: weather::WeatherScene::setWindow(int, int, void*)
// Requires valid scene instance, lifetime and thread context.
