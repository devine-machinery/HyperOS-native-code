@echo off
rem Read-only checks. Some nodes may be absent or blocked by SELinux.
rem Camera properties may include module identifiers; review before sharing.
adb shell getprop ro.product.device
adb shell getprop ro.mi.os.version.incremental
adb shell dumpsys package com.miui.cit | findstr /i "versionName versionCode"
adb shell ls -l /odm/etc/cit_choose_config.json /odm/etc/cit_param_config.json
adb shell cat /sys/devices/virtual/mi_memory/mi_memory_device/ufshcd0/dump_health_desc
adb shell cat /sys/class/drm/card0-DSI-1/panel_info
adb shell cat /sys/class/mi_display/disp-DSI-0/panel_info
adb shell getprop persist.vendor.camera.mi.module.info
adb shell getprop persist.vendor.camera.mi.module.infoext
adb shell getprop persist.vendor.camera.mi.module.infoext2
adb shell settings get global auto_test_mode_on
