// Semantic reconstruction, not original Xiaomi C++ source.
// libhyper_opengl.so: DeviceUtils::setDeviceInfo 0xefd90; getDeviceLevel 0xefe74
float renderScale(int level) { return level == 0 ? 0.5f : 0.75f; }
int effectiveLevel(int level) { return level == -1 ? 1 : level; }
bool isLow(int level) { return effectiveLevel(level) == 0; }
bool isMiddle(int level) { return effectiveLevel(level) == 1; }
bool isHigh(int level) { return effectiveLevel(level) == 2; }
// FrameSync::setFrameRate 0x1019dc; interval in ns
long frameThreshold(int fps) { return fps < 1 ? 0 : (long)(1000000000.0/fps)-1000000; }
// MainScene::setCurentFrameRate(int) at 0x11ab30: RET only.
