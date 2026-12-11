#!/bin/zsh
# 호환성 점검 (실행 + 다시 열기 + 강제 종료 뒤 다시 열기)
#  1) 공간 만들기 → 실행 → 30초 뒤 살아 있고 맨 위인지
#  2) 홈 → 최근 앱에서 맨 앞 카드 누르기(사용자처럼) → 12초 뒤
#  3) 엔진 강제 종료(공간 ⋯ → 강제 종료와 같은 길) → 다시 실행 → 15초 뒤
# 개인용 debug 빌드(kr.yeoreogae.app, EngineTestActivity) 필요. 원본 앱은 실행하지 않는다.
# usage: run_reopen.sh <device> <user> <pkg>...
# 로그 tools/compat/<pkg>-reopen.log (git 제외 *.log), 화면 tools/compat/apk/shots/<pkg>-N.png (git 제외)
D=$1; U=$2; shift 2
here=${0:A:h}
mkdir -p $here/apk/shots
op() {  # engine-test 와 같지만 logcat 을 지우지 않는다
  adb -s $D shell am start -n kr.yeoreogae.app/kr.yeoreogae.debug.EngineTestActivity --es op $1 --es pkg $2 --ei user $U >/dev/null
  for i in $(seq 1 60); do r=$(adb -s $D logcat -d -s YrgEngineTest:I | grep "op=$1 pkg=$2" | tail -1); [[ -n $r ]] && break; sleep 1; done
  echo ${r##*-> }
}
top() { adb -s $D shell dumpsys activity activities | grep -m1 topResumedActivity | grep -oE '[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+' | sed 's#.*/##'; }
alive() { adb -s $D shell "ps -A -o NAME" | awk -v p="$1" '$1==p || index($1,p":")==1' | grep -c . ; }
for P in "$@"; do
  L=$here/$P-reopen.log
  echo "=== $P"
  adb -s $D logcat -c; adb -s $D logcat -b crash -c 2>/dev/null
  echo "install -> $(op install $P)"
  echo "launch -> $(op launch $P)"
  sleep 30
  adb -s $D exec-out screencap -p > $here/apk/shots/$P-1.png
  s1="top=$(top) alive=$(alive $P)"
  adb -s $D shell input keyevent HOME; sleep 5
  adb -s $D shell input keyevent KEYCODE_APP_SWITCH; sleep 3
  adb -s $D shell input tap 540 1200; sleep 12
  adb -s $D exec-out screencap -p > $here/apk/shots/$P-2.png
  s2="top=$(top) alive=$(alive $P)"
  adb -s $D shell input keyevent HOME; sleep 2
  echo "stop -> $(op stop $P)"; sleep 3
  { echo "##### phase 1-2"; adb -s $D logcat -d -v threadtime; adb -s $D logcat -d -b crash; } > $L
  adb -s $D logcat -c; adb -s $D logcat -b crash -c 2>/dev/null
  echo "relaunch -> $(op launch $P)"
  sleep 15
  adb -s $D exec-out screencap -p > $here/apk/shots/$P-3.png
  s3="top=$(top) alive=$(alive $P)"
  { echo "##### phase 3 (after stop)"; adb -s $D logcat -d -v threadtime; adb -s $D logcat -d -b crash; } >> $L
  echo "1[$s1] 2-recents[$s2] 3-after-stop[$s3]"
  grep -E "FATAL EXCEPTION|AndroidRuntime: (Process|java|Caused)|YrgCrash|Fatal signal|Abort message|duplicate process|ANR in|has died|space crash" $L | grep -vE "beginning of" | sort -u -k5 | head -8 | cut -c1-260
  adb -s $D shell input keyevent HOME
  op stop $P >/dev/null
  sleep 2
done
