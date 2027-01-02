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
animator="$(adb shell settings get global animator_duration_scale | tr -d '\r')"
saver="$(adb shell settings get global low_power | tr -d '\r')"
restore() {
  adb shell am force-stop "$pkg" || true
  adb shell wm size reset || true
  adb shell wm density reset || true
  adb shell cmd power set-mode "$([ "$saver" = 1 ] && echo 1 || echo 0)" || true
  adb shell dumpsys battery reset || true
  if [[ "$animator" = null ]]; then adb shell settings delete global animator_duration_scale || true; else adb shell settings put global animator_duration_scale "$animator" || true; fi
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
adb shell settings put global animator_duration_scale 1
adb shell am instrument -w -e expect_animation true -e class 'ro.spotpatru.DeviceRegressionTest#futuristicPortfolioChartsUseRealHistoryAndInteractiveMetals' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/charts-standard-font.txt"
grep -Eq 'OK \(1 test\)' "$out/charts-standard-font.txt"
adb exec-out run-as "$pkg" cat files/portfolio-futuristic.png > "$out/portfolio-futuristic.png"
test -s "$out/portfolio-futuristic.png"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#groupedPortfolioKeepsFiftyThreeHoldingsAndTheirActions' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/grouped-portfolio-standard-font.txt"
grep -Eq 'OK \(1 test\)' "$out/grouped-portfolio-standard-font.txt"
for name in grouped-overview grouped-holdings; do
  adb exec-out run-as "$pkg" cat "files/portfolio-$name.png" > "$out/portfolio-$name.png"
  test -s "$out/portfolio-$name.png"
done
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#metalTapShowsExactPurityValuesAndPagesInSelectedCurrency' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/purity-standard-font.txt"
grep -Eq 'OK \(1 test\)' "$out/purity-standard-font.txt"
adb exec-out run-as "$pkg" cat files/portfolio-purity-breakdown.png > "$out/portfolio-purity-breakdown.png"
test -s "$out/portfolio-purity-breakdown.png"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#quotePurityUsesOriginalMetalIconsAndKeepsCalculatorWorking' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/quote-purity-icons-standard-font.txt"
grep -Eq 'OK \(1 test\)' "$out/quote-purity-icons-standard-font.txt"
for metal in XAU XAG; do
  adb exec-out run-as "$pkg" cat "files/quote-purity-icons-$metal.png" > "$out/quote-purity-icons-$metal.png"
  test -s "$out/quote-purity-icons-$metal.png"
done
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#apiDiagnosticCardAndComparisonRender' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/api-diagnostic-standard-font.txt"
grep -Eq 'OK \(1 test\)' "$out/api-diagnostic-standard-font.txt"
adb exec-out run-as "$pkg" cat files/api-diagnostic-1124.png > "$out/api-diagnostic-1124.png"
test -s "$out/api-diagnostic-1124.png"
# Exercise real power saver with animator scale still enabled, on the disposable emulator.
adb shell dumpsys battery unplug
adb shell cmd power set-mode 1
adb shell am instrument -w -e expect_power_saver true -e class 'ro.spotpatru.DeviceRegressionTest#futuristicPortfolioChartsUseRealHistoryAndInteractiveMetals' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/charts-power-saver.txt"
grep -Eq 'OK \(1 test\)' "$out/charts-power-saver.txt"
adb shell cmd power set-mode 0
adb shell dumpsys battery reset
adb shell settings put global animator_duration_scale 0
adb shell settings put system font_scale 1.5
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#accessibilityNavigationAndStateOnConfiguredDisplay' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/accessibility-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/accessibility-large-font.txt"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#portfolioMetalTotalsRenderAllHoldingsAndSwitchCurrencies' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/portfolio-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/portfolio-large-font.txt"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#futuristicPortfolioChartsUseRealHistoryAndInteractiveMetals' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/charts-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/charts-large-font.txt"
adb exec-out run-as "$pkg" cat files/portfolio-futuristic.png > "$out/portfolio-futuristic-large-font.png"
test -s "$out/portfolio-futuristic-large-font.png"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#groupedPortfolioKeepsFiftyThreeHoldingsAndTheirActions' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/grouped-portfolio-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/grouped-portfolio-large-font.txt"
for name in grouped-overview grouped-holdings; do
  adb exec-out run-as "$pkg" cat "files/portfolio-$name.png" > "$out/portfolio-$name-large-font.png"
  test -s "$out/portfolio-$name-large-font.png"
done
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#metalTapShowsExactPurityValuesAndPagesInSelectedCurrency' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/purity-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/purity-large-font.txt"
adb exec-out run-as "$pkg" cat files/portfolio-purity-breakdown.png > "$out/portfolio-purity-breakdown-large-font.png"
test -s "$out/portfolio-purity-breakdown-large-font.png"
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#quotePurityUsesOriginalMetalIconsAndKeepsCalculatorWorking' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/quote-purity-icons-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/quote-purity-icons-large-font.txt"
for metal in XAU XAG; do
  adb exec-out run-as "$pkg" cat "files/quote-purity-icons-$metal.png" > "$out/quote-purity-icons-$metal-large-font.png"
  test -s "$out/quote-purity-icons-$metal-large-font.png"
done
adb shell am instrument -w -e class 'ro.spotpatru.DeviceRegressionTest#apiDiagnosticCardAndComparisonRender' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/api-diagnostic-large-font.txt"
grep -Eq 'OK \(1 test\)' "$out/api-diagnostic-large-font.txt"
adb exec-out run-as "$pkg" cat files/api-diagnostic-1124.png > "$out/api-diagnostic-1124-large-font.png"
test -s "$out/api-diagnostic-1124-large-font.png"
# Real viewport captures of every primary tab and the key detail surfaces.
visual1126() {
  local scale="$1" suffix="$2"
  adb shell am force-stop "$pkg"
  adb shell settings put system font_scale "$scale"
  adb shell am instrument -w -e class 'ro.spotpatru.FunctionalAudit1125Test#visualLayoutAndControls1126' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/visual-1126-$suffix.txt"
  grep -Eq 'OK \(1 test\)' "$out/visual-1126-$suffix.txt"
  for name in quotes source portfolio purity holdings alerts settings api; do
    adb exec-out run-as "$pkg" cat "files/visual-1126-$name.png" > "$out/visual-1126-$name-$suffix.png"
    test -s "$out/visual-1126-$name-$suffix.png"
  done
}
adb shell am instrument -w -e class 'ro.spotpatru.FunctionalAudit1125Test#englishControls1129' "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/english.txt"
grep -Eq 'OK \(1 test\)' "$out/english.txt"
for name in study-en alerts-en; do
  adb exec-out run-as "$pkg" cat "files/visual-1126-$name.png" > "$out/$name.png"
  test -s "$out/$name.png"
done
visual1126 1.0 standard
visual1126 1.5 large
visual1126 2.0 maximum
adb shell wm size 1280x720
visual1126 1.0 landscape
adb shell wm size 720x1280
adb shell settings put system font_scale 1.0
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/ro.spotpatru.Spot" | tee "$out/startup.txt"
grep -q 'Status: ok' "$out/startup.txt"
sleep 2
adb shell dumpsys meminfo "$pkg" > "$out/meminfo.txt"
adb shell dumpsys gfxinfo "$pkg" > "$out/gfxinfo.txt"
adb shell dumpsys batterystats "$pkg" > "$out/batterystats-emulator.txt" || true
for pass in 1 2 3 4; do
  adb shell am force-stop "$pkg"
  adb shell am start -W -n "$pkg/ro.spotpatru.Spot" >> "$out/startup.txt"
  sleep 1
done
adb shell dumpsys gfxinfo "$pkg" reset >/dev/null
for pass in 1 2 3; do
  adb shell input swipe 380 900 380 280 450
  adb shell input swipe 380 280 380 900 450
done
adb shell dumpsys gfxinfo "$pkg" > "$out/scroll.txt"
