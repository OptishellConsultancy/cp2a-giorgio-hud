#!/usr/bin/env bash
# Record what the box logs while each knob action is worked. Read-only apart
# from clearing the box's log buffer.
# Usage: bash knob_capture.sh [box-ip:port]
# Output goes to ~/knob-capture-*, outside the repo: logs can hold phone names
# and Bluetooth addresses.
set -u

command -v adb >/dev/null || { echo "adb not found"; exit 1; }
if [ $# -ge 1 ]; then
  adb connect "$1"
  export ANDROID_SERIAL="$1"
fi
adb get-state >/dev/null || { echo "no box connected"; exit 1; }

out="$HOME/knob-capture-$(date +%Y%m%d-%H%M%S)"
mkdir -p "$out"

dump() { adb logcat -b all -d -v threadtime >"$out/$1.log"; }

# First, whatever is still buffered from start-up, when the car and box
# agree which controls exist.
dump startup
adb shell getevent -pl >"$out/input-devices.txt" 2>&1
adb logcat -G 16M

echo "Start Android Auto on the box. Keep the car parked."
for action in nothing turn tilt_left tilt_right tilt_up tilt_down; do
  read -r -p "Next: $action. Press Enter, then do it 3 times slowly. "
  adb logcat -b all -c
  read -r -p "Done? Press Enter. "
  dump "$action"
  if [ "$action" = tilt_left ]; then
    read -r -p "Get back into Android Auto, then press Enter. "
  fi
done

echo
echo "Lines mentioning the knob handlers, per file:"
grep -c -i -E 'lyhid|carlife|knob|touchpad|hid' "$out"/*.log
echo "Saved in $out"
