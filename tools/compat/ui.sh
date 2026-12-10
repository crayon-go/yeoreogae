#!/bin/zsh
# 에뮬레이터 화면의 글자·설명과 위치만 뽑기. usage: ui.sh [serial]
adb -s ${1:-emulator-5554} exec-out uiautomator dump /dev/tty 2>/dev/null | python3 -c "
import sys,re
for m in re.finditer(r'(?:text|content-desc)=\"([^\"]+)\"[^>]*bounds=\"([^\"]+)\"', sys.stdin.read()): print(m.group(1), m.group(2))"
