#!/bin/zsh
# 에뮬레이터 Play 스토어에서 앱을 차례로 설치한다 (호환성 점검용).
# usage: play-install.sh <device> <pkg>...
D=$1; shift
here=${0:A:h}
for P in "$@"; do
  if adb -s $D shell pm path $P >/dev/null 2>&1; then echo "$P already"; continue; fi
  adb -s $D shell am start -a android.intent.action.VIEW -d "market://details?id=$P" >/dev/null
  sleep 6
  $here/../tap-text.sh $D "Install" >/dev/null || $here/../tap-text.sh $D "설치" >/dev/null || { echo "$P no-install-button"; continue; }
  ok=0
  for i in $(seq 1 90); do
    sleep 4
    if adb -s $D shell pm path $P >/dev/null 2>&1; then ok=1; break; fi
  done
  [[ $ok == 1 ]] && echo "$P installed" || echo "$P timeout"
done
