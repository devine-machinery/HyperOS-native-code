//! Semantic reconstruction (not Xiaomi source).
//! .338 native FFI wire__...SfAnimAgent_is_sf_anim_supported_impl @ 0x8f5544;
//! .311 @ 0x8f4968.
//! .338 property read: 0x8f5704..0x8f5748; version dlsym: 0x8f56b4..0x8f56f0;
//! .338 comparisons: 0x8f5750..0x8f57c4; false path: 0x8f5990.
//! get_string wraps SystemProperties_get_string, not Android Settings provider.
pub fn is_sf_anim_supported(version_api: Option<i32>, prop: &str) -> bool {
    let version = version_api.unwrap_or(0);
    match prop {
        "false" | "0" => false,
        "true" | "1" => version > 0,
        _ => version > 2,
    }
}
// Native WindowTransitionUtil merge initializer .338 0xa194dc, .311 0xa19920.
// Reads persist.sys.remote_to_recents via SystemProperties_get_bool(default false).
// Phone/pad/fold booleans are computed and logged; the returned value is property result.
pub fn is_merge_animation_supported(prop: Option<bool>) -> bool {
    prop.unwrap_or(false)
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn default_threshold() {
        assert!(!is_sf_anim_supported(Some(2), ""));
        assert!(is_sf_anim_supported(Some(3), ""));
    }
    #[test] fn override_threshold() {
        assert!(is_sf_anim_supported(Some(1), "true"));
        assert!(!is_sf_anim_supported(None, "true"));
        assert!(!is_sf_anim_supported(Some(4), "false"));
    }
}
