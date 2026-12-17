#!/bin/zsh
# 폰 시험 도우미 (맨 앞 앱을 확인한 뒤에만 화면을 읽고 누른다)
# usage: p.sh texts | tap X Y | shot NAME | top      (ALLOW 환경 변수로 허용 패키지 정규식 바꿈)
S=${S:-R3KL702H30X}; ALLOW=${ALLOW:-kr\\.yeoreogae\\.app/kr\\.yeoreogae\\..*}; D=${0:A:h}/logs/$(date +%F); mkdir -p $D
cd ${0:A:h}
# 맨 앞 화면의 '패키지/클래스'. 공간 앱 화면도 패키지는 kr.yeoreogae.app 이라 클래스까지 본다 (공간 화면 = top.niunaijun 프록시)
top() { adb -s $S shell dumpsys activity activities | grep -m1 -E "topResumedActivity" | sed -E 's/.* ([a-zA-Z0-9_.]+\/[a-zA-Z0-9_.$]+).*/\1/'; }
T=$(top)
[[ $1 == top ]] && { echo $T; exit 0; }
if [[ ! $T =~ ^($ALLOW)$ ]]; then echo "STOP 맨 앞 앱=$T"; exit 1; fi
case $1 in
  texts) adb -s $S shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb -s $S exec-out cat /sdcard/ui.xml > $D/.ui.xml; adb -s $S shell rm -f /sdcard/ui.xml
         python3 -I -c "import re,sys;s=open(sys.argv[1],encoding='utf-8').read();print([(t,b) for t,b in re.findall(r'text=\"([^\"]+)\"[^>]*bounds=\"([^\"]+)\"',s)])" $D/.ui.xml; rm -f $D/.ui.xml ;;
  tap) adb -s $S shell input tap $2 $3 ;;
  shot) adb -s $S exec-out screencap -p > $D/$2.png; echo $D/$2.png ;;
esac
