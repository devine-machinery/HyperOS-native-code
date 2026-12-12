// Reconstructed subset, not original Dart AOT source.
// The two system capabilities are cached independently; no Ultra requirement in native SF support.
class LauncherGates {
  bool? _cachedSfSupport;
  bool? _cachedMergeSupport;
  bool sfEnabled(bool Function() nativeSupport) => _cachedSfSupport ??= nativeSupport();
  bool mergeEnabled(bool Function() nativeSupport) => _cachedMergeSupport ??= nativeSupport();
}
// .338 LandscapeRotationUtils.isLandscapeAppRotationEnabled: 0x9eaf18.
// Valid known-level inputs only; unknown enum ordinal not decoded.
bool isLandscapeAppRotationEnabled(int validLevel) => validLevel >= 3;
// .338 LandscapeRotationUtils.sfRotationAnimationEnabled: 0x9eaefc.
// Calls the landscape getter, discards result and returns false. Side effect/exception can persist.
bool sfRotationAnimationEnabled(bool Function() landscapeGetter) {
  landscapeGetter();
  return false;
}
// .338 DeviceConfig.supportsStackStyle 0xa07054.
// phoneFieldDf is an unidentified nullable boolean read at field offset 0xdf.
bool supportsStackStyle(int validLevel, bool isPhone, bool? phoneFieldDf) {
  if (validLevel < 3) return false;
  if (!isPhone) return true;
  return phoneFieldDf ?? false;
}
// .338 DeviceConfig.isUltraModel 0x1e41c50: catches failure and returns false.
bool isUltraModel(int Function() getLevel) {
  try { return getLevel() == 4; } catch (_) { return false; }
}
// Both preference builders and the shortcut settings loader check level >= 3.
bool sideSlideHoldLevelGate(int validLevel) => validLevel >= 3;
// Full availability also requires MiShortcutUtils.isSideSlideHoldFeatureSupported and other gates.
// SfAnimDelegate.canUseSfMode is NOT reconstructed instruction-for-instruction; use assembly.
