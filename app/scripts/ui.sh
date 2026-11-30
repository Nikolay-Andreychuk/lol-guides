#!/usr/bin/env bash
# Drives the app on a connected emulator for screenshots and manual checks.
#   ui.sh dump              texts and content descriptions on screen, with bounds
#   ui.sh tap "<text>"      taps the first node whose text or content description equals <text>
#   ui.sh shot <file.png>   saves a screenshot on the host
# ANDROID_SERIAL picks the device (default emulator-5554).
set -euo pipefail
export ANDROID_SERIAL="${ANDROID_SERIAL:-emulator-5554}"

dump_xml() {
  adb exec-out uiautomator dump /dev/tty 2>/dev/null | sed 's/UI hierchary dumped to.*//'
}

nodes() {
  python3 -c '
import sys, xml.etree.ElementTree as ET
root = ET.fromstring(sys.stdin.read())
for n in root.iter("node"):
    t, d = n.get("text", ""), n.get("content-desc", "")
    if t or d:
        print(t, d, n.get("bounds"), sep=" | ")
'
}

case "${1:-}" in
  dump) dump_xml | nodes ;;
  tap)
    want="$2"
    xy=$(dump_xml | nodes | python3 -c '
import re, sys
want = sys.argv[1]
for line in sys.stdin:
    t, d, b = [s.strip() for s in line.rsplit(" | ", 2)]
    if want in (t, d):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", b))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
' "$want")
    [ -n "$xy" ] || { echo "not on screen: $want" >&2; exit 1; }
    adb shell input tap $xy
    ;;
  shot) adb exec-out screencap -p > "$2" ;;
  *) sed -n '2,6p' "$0"; exit 2 ;;
esac
