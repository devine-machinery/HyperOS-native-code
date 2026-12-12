@echo off
setlocal
adb devices
(
 echo === DEVICE ===
 adb shell getprop ro.product.device
 adb shell getprop ro.build.version.incremental
 adb shell getprop ro.product.model
 adb shell getprop ro.build.version.sdk
 echo === CLASSIFICATION ===
 adb shell getprop persist.sys.computilityV2.devicelevel
 adb shell getprop persist.sys.computility.cpulevel
 adb shell getprop persist.sys.computility.gpulevel
 adb shell getprop ro.config.device_level_for_animation
 echo === SF AND MERGE ===
 adb shell getprop persist.miui.home_sf_anim
 adb shell getprop persist.sys.remote_to_recents
 adb shell getprop persist.sys.pre_startup
 adb shell settings get global animator_duration_scale
 echo === SELECTED LOGS ===
 adb logcat -d -v brief ^| findstr /i /c:"DeviceLevelV2" /c:"is_sf_anim_supported" /c:"WindowTransitionUtil init merge flag" /c:"[SF-ANIM]" /c:"canUseSfMode: skip"
) > "%~dp0xiaomi15_sf_report.txt" 2>&1
 echo Review the report before sharing. Only read operations were requested.
endlocal
