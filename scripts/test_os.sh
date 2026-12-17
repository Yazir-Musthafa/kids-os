#!/usr/bin/env bash
set -euo pipefail

PASS_COUNT=0
FAIL_COUNT=0

report_pass() {
    echo "[PASS] $1"
    PASS_COUNT=$((PASS_COUNT + 1))
}

report_fail() {
    echo "[FAIL] $1"
    FAIL_COUNT=$((FAIL_COUNT + 1))
}

echo "Waiting for Kids OS emulator/device via adb..."
adb wait-for-device

# 1. Boot completed & boot animation present
boot_done=""
for _ in $(seq 1 60); do
    boot_done="$(adb shell getprop sys.boot_completed | tr -d '\r')"
    if [[ "$boot_done" == "1" ]]; then
        break
    fi
    sleep 2
done

if [[ "$boot_done" == "1" ]] && adb shell ls /system/media/bootanimation.zip >/dev/null 2>&1; then
    report_pass "sys.boot_completed=1 and /system/media/bootanimation.zip present"
else
    report_fail "Boot check failed (sys.boot_completed='$boot_done' or bootanimation.zip missing)"
fi

# 2. Kids OS product identity properties
model="$(adb shell getprop ro.product.model | tr -d '\r')"
display_id="$(adb shell getprop ro.build.display.id | tr -d '\r')"
if [[ "$model" == "Kids OS" && "$display_id" == "KidsOS 1.0" ]]; then
    report_pass "Device identity verified (ro.product.model='$model', ro.build.display.id='$display_id')"
else
    report_fail "Unexpected identity (ro.product.model='$model', ro.build.display.id='$display_id')"
fi

# 3. HOME intent resolves exclusively to com.kidsos.launcher
resolved_home="$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n 1 | tr -d '\r')"
home_candidates="$(adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep -c '/' || true)"
if [[ "$resolved_home" == com.kidsos.launcher/* && "$home_candidates" -eq 1 ]]; then
    report_pass "HOME intent resolves exclusively to $resolved_home"
else
    report_fail "HOME resolution mismatch (resolved='$resolved_home', count='$home_candidates')"
fi

# 4. Launcher3 / QuickStep not installed
launcher3_pkgs="$(adb shell pm list packages | tr -d '\r' | grep -iE 'launcher3|quickstep' || true)"
if [[ -z "$launcher3_pkgs" ]]; then
    report_pass "Launcher3 / QuickStep are not installed"
else
    report_fail "Found competing launcher packages: $launcher3_pkgs"
fi

# 5. KidsLauncher lives in /system/priv-app and cannot be uninstalled
apk_path="$(adb shell pm path com.kidsos.launcher | tr -d '\r')"
uninstall_out="$(adb shell pm uninstall com.kidsos.launcher 2>&1 || true)"
if [[ "$apk_path" == package:/system/priv-app/KidsLauncher/* && "$uninstall_out" != *"Success"* ]]; then
    report_pass "KidsLauncher resides in /system/priv-app and uninstall is blocked"
else
    report_fail "Priv-app/uninstall check failed (path='$apk_path', uninstall='$uninstall_out')"
fi

# 6. android.settings.SETTINGS opens Kids Settings; HOME_SETTINGS blocked
settings_resolved="$(adb shell cmd package resolve-activity --brief -a android.settings.SETTINGS | tail -n 1 | tr -d '\r')"
home_settings_resolved="$(adb shell cmd package resolve-activity --brief -a android.settings.HOME_SETTINGS | tail -n 1 | tr -d '\r')"
if [[ "$settings_resolved" == com.kidsos.settings/* && "$home_settings_resolved" == com.kidsos.settings/* ]]; then
    report_pass "Settings & Home-Settings intents routed cleanly to Kids Settings ($settings_resolved)"
else
    report_fail "Settings routing mismatch (SETTINGS='$settings_resolved', HOME_SETTINGS='$home_settings_resolved')"
fi

# 7. Icon retheme broadcast check
retheme_out="$(adb shell am broadcast -a com.kidsos.launcher.RETHEME_ICONS -n com.kidsos.launcher/.system.PackageIconReceiver 2>&1 || true)"
if [[ "$retheme_out" == *"result=0"* ]]; then
    report_pass "RETHEME_ICONS broadcast succeeded"
else
    report_fail "RETHEME_ICONS broadcast failed ($retheme_out)"
fi

# 8. Instrumentation / UIAutomator tests
if adb shell pm list instrumentation | grep -q "com.kidsos.launcher.tests"; then
    instr_out="$(adb shell am instrument -w com.kidsos.launcher.tests/androidx.test.runner.AndroidJUnitRunner 2>&1 || true)"
    echo "$instr_out"
    if [[ "$instr_out" == *"OK ("* ]]; then
        report_pass "Instrumentation tests passed (PIN, whitelist, time-limit, overdue lock)"
    else
        report_fail "Instrumentation tests reported failures"
    fi
else
    report_fail "KidsLauncherTests instrumentation APK not installed on device (run 'm KidsLauncherTests' and adb install)"
fi

echo ""
echo "============================================================"
echo " Kids OS Verification Summary: $PASS_COUNT PASS / $FAIL_COUNT FAIL"
echo "============================================================"
(( FAIL_COUNT == 0 ))
