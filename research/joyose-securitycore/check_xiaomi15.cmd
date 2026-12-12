@echo off
chcp 65001 >nul
adb shell getprop ro.product.device
adb shell getprop ro.product.real_model
adb shell getprop ro.board.platform
adb shell getprop persist.sys.computilityV2.devicelevel
adb shell getprop persist.sys.smartop.support_dynamic_performance
adb shell getprop persist.sys.adaptive.targetfps.algorithm
adb shell getprop persist.sys.auto.vrs
adb shell getprop persist.sys.resolutiontuner.enable
adb shell getprop ro.config.miui_desktop_mode_enabled
adb shell settings get global VRS_SOC
adb shell settings get global DYNAMIC_PERFORMANCE_DEFAULT_STATUS
adb shell settings get global DYNAMIC_PERFORMANCE_STATUS
adb shell settings get global miui_multiple_split_resolved_max_stages
adb shell dumpsys package com.xiaomi.joyose | findstr /i "versionName versionCode"
adb shell dumpsys package com.miui.securitycore | findstr /i "versionName versionCode"
adb logcat -d -t 3000 | findstr /i "SmartGamingGameTargetFpsMonitor DynamicPerformanceController MiWLCManager GPUTunerService ComputilityLevelV2"
