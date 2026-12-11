#!/bin/zsh
# 에뮬레이터 Play 스토어에서 앱 하나 설치 (UI 자동화). 이미 로그인된 스토어가 있어야 함. 결제·로그인은 하지 않는다.
# usage: ps_install.sh <device> <pkg>   → 끝나면 "installed" / "already" / "fail: 이유"
D=$1; P=$2
adb -s $D shell pm path $P >/dev/null 2>&1 && { echo already; exit 0; }
adb -s $D shell am start -a android.intent.action.VIEW -d "market://details?id=$P" -p com.android.vending >/dev/null
find_btn() {  # 설치 버튼 좌표 (한국어·영어 화면)
  adb -s $D exec-out uiautomator dump /dev/tty 2>/dev/null | python3 -I -c "
import sys,re
x=sys.stdin.read()
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0)
    t=re.search(r'text=\"([^\"]*)\"',n).group(1); c=re.search(r'content-desc=\"([^\"]*)\"',n).group(1)
    if t in ('설치','Install') or c in ('설치','Install'):
        a,b,cc,d=map(int,re.search(r'bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',n).groups()); print((a+cc)//2,(b+d)//2); break
"
}
for i in $(seq 1 15); do
  xy=$(find_btn); [[ -n $xy ]] && break; sleep 2
done
[[ -z $xy ]] && { echo "fail: no install button"; adb -s $D shell input keyevent HOME; exit 1; }
adb -s $D shell input tap ${=xy}
for i in $(seq 1 120); do
  adb -s $D shell pm path $P >/dev/null 2>&1 && { sleep 3; echo installed; adb -s $D shell input keyevent HOME; exit 0; }
  sleep 3
done
echo "fail: timeout"; adb -s $D shell input keyevent HOME; exit 1
