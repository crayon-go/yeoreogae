#!/bin/zsh
# 링크 시험 페이지에서 한 줄 누르고 결과 보기. usage: tap.sh <y(원본 px)> <이름>
D=emulator-5556
adb -s $D logcat -c
adb -s $D shell input tap 400 $1; sleep 7
adb -s $D exec-out screencap -p > ${0:A:h}/../apk/shots/link-$2.png
adb -s $D shell dumpsys activity activities | grep -m1 topResumedActivity
adb -s $D logcat -d | grep -E "CommonStub: Hook in|START u0|ActivityTaskManager: START|OAuthLogin|Exception" | cut -c1-330 | head -12
