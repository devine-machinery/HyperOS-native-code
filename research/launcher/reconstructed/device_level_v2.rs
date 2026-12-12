//! Semantic reconstruction, NOT original Xiaomi source. Pure model; no device writes.
//! Native .338 0xa1a168, .311 0xa1a5ac; Dart initialize .338 0x1e1c434.
#[derive(Debug, Copy, Clone, PartialEq, Eq)]
pub enum LevelV2 { Unknown, Low, Mid, High, Ultra }
#[derive(Debug)]
pub struct DeviceLevelV2 {
    pub raw_level: i32,
    pub version: i32,
    pub level: LevelV2,
    pub abi_version: Option<i32>,
    pub abi_level: Option<i32>,
}
impl DeviceLevelV2 {
    // Native reads SystemProperties_get_i32("persist.sys.computilityV2.devicelevel", -1).
    // Separate ABI APIs: ComputilityLevel_get_computility_version_v2 / _level_v2.
    // Native state is stored in a lazy OnceCell. Inputs model this state.
    pub fn from_inputs(raw_level: i32, abi_version: Option<i32>, abi_level: Option<i32>) -> Self {
        let level = match raw_level {
            1 => LevelV2::Low, 2 => LevelV2::Mid, 3 => LevelV2::High,
            4 => LevelV2::Ultra, _ => LevelV2::Unknown,
        };
        let version = if raw_level > 0 { 2026 } else { 0 };
        Self { raw_level, version, level, abi_version, abi_level }
    }
    pub fn native_level(&self) -> i32 { match self.level {
        LevelV2::Low => 1, LevelV2::Mid => 2, LevelV2::High => 3,
        LevelV2::Ultra => 4, LevelV2::Unknown => -1,
    }}
    pub fn is_ultra(&self) -> bool { self.level == LevelV2::Ultra }
    pub fn is_high(&self) -> bool { self.level == LevelV2::High }
    pub fn is_low(&self) -> bool { self.level == LevelV2::Low }
    // Known 1..4 only; exact unknown Dart enum ordinal was not recovered.
    pub fn is_high_or_above(&self) -> Option<bool> { match self.level {
        LevelV2::Unknown => None, _ => Some(self.native_level() >= 3),
    }}
    pub fn is_mid_or_below(&self) -> Option<bool> { match self.level {
        LevelV2::Unknown => None, _ => Some(self.native_level() <= 2),
    }}
}
