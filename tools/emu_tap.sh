#!/bin/bash
# usage: emu_tap.sh text|desc <value>  — taps center of first matching node
ADB="C:/Users/djnat/AppData/Local/Android/Sdk/platform-tools/adb.exe"
export MSYS_NO_PATHCONV=1
MODE="$1"; VAL="$2"
"$ADB" -s emulator-5554 shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
XML="$("$ADB" -s emulator-5554 shell cat /sdcard/ui.xml)"
if [ "$MODE" = "text" ]; then
  NODE="$(printf '%s' "$XML" | grep -o "text=\"$VAL\"[^>]*" | head -1)"
else
  NODE="$(printf '%s' "$XML" | grep -o "content-desc=\"$VAL\"[^>]*" | head -1)"
fi
BOUNDS="$(printf '%s' "$NODE" | grep -o 'bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' | head -1)"
if [ -z "$BOUNDS" ]; then echo "NOT_FOUND: $MODE $VAL"; exit 1; fi
NUMS="$(printf '%s' "$BOUNDS" | grep -o '[0-9]*' | tr '\n' ' ')"
read -r x1 y1 x2 y2 <<< "$NUMS"
CX=$(( (x1 + x2) / 2 )); CY=$(( (y1 + y2) / 2 ))
"$ADB" -s emulator-5554 shell input tap "$CX" "$CY"
echo "TAPPED $MODE $VAL at $CX,$CY"