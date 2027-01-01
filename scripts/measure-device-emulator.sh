#!/usr/bin/env bash
# Measurements on CI emulators only, not a physical-device battery benchmark.
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
case "$(adb get-serialno)" in emulator-*) ;; *) exit 1;; esac
pkg=ro.spotpatru.validation
out=app/build/reports/metal-device
mkdir -p "$out"
adb logcat -d -s MetalPerf:I '*:S' > "$out/backup-memory.txt"
font="$(adb shell settings get system font_scale | tr -d '\r')"
restore() {
  adb shell am force-stop "$pkg" || true
  adb shell wm size reset || true
  adb shell wm density reset || true
  if [[ "$font" = null ]]; then adb shell settings delete system font_scale || true; else adb shell settings put system font_scale "$font" || true; fi
}
trap restore EXIT
adb shell am force-stop "$pkg"
adb shell wm size 720x1280
adb shell wm density 320
adb shell settings put system font_scale 1.0
adb install -r app/build/outputs/apk/debug/app-debug.apk
testapk="$(find app/build/outputs/apk/androidTest -name '*.apk' -print -quit)"
test -n "$testapk"
adb install -r "$testapk"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#futuristicPortfolioChartsUseRealHistoryAndInteractiveMetals' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/charts-standard-font.txt"
grep -Eq 'OK \(1 test\)' "$out/charts-standard-font.txt"
adb exec-out run-as "$pkg" cat files/portfolio-futuristic.png > "$out/portfolio-futuristic.png"
test -s "$out/portfolio-futuristic.png"
adb shell settings put system font_scale 1.5
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#accessibilityNavigationAndStateOnConfiguredDisplay' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/accessibility-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/accessibility-large-font.txt"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#portfolioMetalTotalsRenderAllHoldingsAndSwitchCurrencies' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/portfolio-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/portfolio-large-font.txt"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#futuristicPortfolioChartsUseRealHistoryAndInteractiveMetals' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/charts-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/charts-large-font.txt"
adb exec-out run-as "$pkg" cat files/portfolio-futuristic.png > "$out/portfolio-futuristic-large-font.png"
test -s "$out/portfolio-futuristic-large-font.png"
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/ro.spotpatru.Spot" | tee "$out/startup.txt"
grep -q 'Status: ok' "$out/startup.txt"
sleep 2
adb shell dumpsys meminfo "$pkg" > "$out/meminfo.txt"
adb shell dumpsys gfxinfo "$pkg" > "$out/gfxinfo.txt"
adb shell dumpsys batterystats "$pkg" > "$out/batterystats-emulator.txt" || true
