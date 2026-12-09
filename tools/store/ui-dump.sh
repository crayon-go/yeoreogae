#!/bin/zsh
# 지금 화면의 글자·설명과 위치를 보여 준다: tools/store/ui-dump.sh [serial]
S=${1:-emulator-5554}
adb -s $S shell uiautomator dump /sdcard/ui.xml >/dev/null && adb -s $S shell cat /sdcard/ui.xml | python3 -c '
import sys,re
x=sys.stdin.read()
for m in re.finditer(r"(text|content-desc)=\"([^\"]+)\"[^>]*bounds=\"([^\"]+)\"",x): print(m.group(2), m.group(3))'
