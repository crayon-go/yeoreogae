#!/bin/bash
# 앱을 N번 새로 켜서 시작 중 크래시가 몇 번 나는지 센다 (C9 큰 글꼴 시작 크래시 확인용)
# 사용: tools/compat/launch_stress.sh <패키지> <횟수> [font_scale]
PKG=${1:-com.mintchoco.yeoreogae}; N=${2:-15}; FS=${3:-1.5}
adb shell settings put system font_scale $FS
crash=0
for i in $(seq 1 $N); do
  adb shell am force-stop $PKG; adb logcat -c
  adb shell am start -W -n $PKG/kr.yeoreogae.ui.MainActivity >/dev/null 2>&1
  sleep 3
  c=$(adb logcat -d | grep -c "Window couldn't find content container view\|FATAL EXCEPTION: main")
  [ "$c" -gt 0 ] && crash=$((crash+1)) && echo "run $i: crash (alive pid=$(adb shell pidof $PKG))"
done
echo "$PKG font=$FS crashes=$crash/$N"
