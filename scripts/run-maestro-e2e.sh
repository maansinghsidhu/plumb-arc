#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.plumbarc"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Verify actual installed package ID
if ! adb shell pm list packages | grep -q "package:${APP_ID}"; then
  echo "::error::Expected package ${APP_ID} not found on device!"
  exit 1
fi

# Clear logcat buffer before E2E run for strict 0-crash assertion
adb logcat -c

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --test-output-dir maestro-artifacts/buttons \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "::error::No .maestro/*.yaml flows found!"
  MAESTRO_EXIT=1
fi

find "$HOME/.maestro" maestro-artifacts -maxdepth 6 -type f -name '[0-9][0-9]_*.png' \
  -exec cp -n {} maestro-artifacts/buttons/ \; 2>/dev/null || true
ls -la maestro-artifacts/buttons | head -n 80 || true

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Capture Maestro logcat before 13-language sweep
adb logcat -d > maestro-artifacts/logcat.txt || true

# 13-Language Real Emulator Screenshot Sweep
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
echo "=== Starting 13-language real emulator screenshot sweep ==="
for LOCALE in "${LOCALES[@]}"; do
  echo "Capturing locale: ${LOCALE}"
  adb logcat -c
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  adb shell am start -W -n "${APP_ID}/.MainActivity" >/dev/null
  sleep 2.5
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  adb shell am start -W -a android.intent.action.VIEW -d "plumbarc://settings" "$APP_ID" >/dev/null
  sleep 1.5
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"

  LOCALE_LOG=$(adb logcat -d || true)
  echo "=== LOGCAT LOCALE ${LOCALE} ===" >> maestro-artifacts/logcat.txt
  echo "$LOCALE_LOG" >> maestro-artifacts/logcat.txt
  if echo "$LOCALE_LOG" | grep -E "FATAL EXCEPTION|ANR in ${APP_ID}" >/dev/null 2>&1; then
    echo "::error::Crash detected in locale ${LOCALE}!"
    echo "$LOCALE_LOG" | grep -A 25 -E "FATAL EXCEPTION|ANR in ${APP_ID}" | head -n 60
    MAESTRO_EXIT=1
  fi
done

# Reset app locale
adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Generate Contact Sheets using Python Pillow
echo "=== Generating contact sheets ==="
python3 -m pip install --quiet pillow || true
python3 - <<'PY'
import glob
import math
import os
from PIL import Image, ImageDraw, ImageFont

def make_contact_sheet(pattern, out_path, cols=6, thumb_w=270, thumb_h=585):
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No files matched {pattern}")
        return
    rows = math.ceil(len(files) / cols)
    pad = 12
    label_h = 26
    sheet_w = cols * (thumb_w + pad) + pad
    sheet_h = rows * (thumb_h + label_h + pad) + pad
    sheet = Image.new("RGB", (sheet_w, sheet_h), (24, 28, 32))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()
    for idx, path in enumerate(files):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        try:
            with Image.open(path) as im:
                im_rgb = im.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
                sheet.paste(im_rgb, (x, y))
        except Exception as exc:
            draw.rectangle([x, y, x + thumb_w, y + thumb_h], outline=(255, 80, 80))
            draw.text((x + 6, y + 6), f"ERR: {exc}", fill=(255, 80, 80), font=font)
        label = os.path.basename(path)
        draw.text((x + 4, y + thumb_h + 6), label[:36], fill=(220, 230, 240), font=font)
    sheet.save(out_path)
    print(f"Saved {out_path} ({len(files)} images)")

make_contact_sheet("maestro-artifacts/buttons/[0-9][0-9]_*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=6)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=6)
PY

# Strict 0-crash assertion across combined logcat
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: ${APP_ID}|ANR in ${APP_ID}" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "${APP_ID}"; then
  echo "::error::Logcat 0-crash assertion FAILED for ${APP_ID}!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in ${APP_ID}" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for ${APP_ID} across Maestro + 13 locales."

exit $MAESTRO_EXIT
