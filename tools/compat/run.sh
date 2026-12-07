#!/bin/zsh
# 인기 앱 호환성 점검: 공간 만들기 → 실행 → 20초 뒤 화면·크래시 기록.
# 개인용 debug 빌드(kr.yeoreogae.app, EngineTestActivity)가 설치돼 있어야 한다.
# usage: run.sh <device> <user> <pkg>...
D=$1; U=$2; shift 2
here=${0:A:h}; ET=$here/../engine-test.sh
mkdir -p $here/shots
for P in "$@"; do
  echo "=== $P"
  $ET $D install $P $U | sed 's/.*-> /install -> /'
  adb -s $D logcat -c
  $ET $D launch $P $U | sed 's/.*-> /launch -> /'
  sleep 20
  adb -s $D exec-out screencap -p > $here/shots/$P.png
  echo "top: $(adb -s $D shell dumpsys activity activities | grep -m1 topResumedActivity | grep -oE '[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+')"
  adb -s $D logcat -d -b crash | grep -E "FATAL|Process:|Exception|Error" | head -6
  adb -s $D logcat -d | grep -E "AndroidRuntime: (FATAL|Process|java|Caused)" | head -6
  adb -s $D shell input keyevent HOME
  $ET $D stop $P $U >/dev/null
  sleep 2
done
