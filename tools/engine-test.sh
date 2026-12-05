#!/bin/zsh
# usage: et.sh <device> <op> <pkg> <user>
D=$1; adb -s $D logcat -c
adb -s $D shell am start -n kr.yeoreogae.app/kr.yeoreogae.debug.EngineTestActivity --es op $2 --es pkg $3 --ei user $4 >/dev/null
for i in $(seq 1 60); do adb -s $D logcat -d -s YrgEngineTest | grep -q "op=" && break; sleep 1; done
adb -s $D logcat -d -s YrgEngineTest:I | grep "op="
