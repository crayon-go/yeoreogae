#!/bin/zsh
# 전수 점검용: 개인판(kr.yeoreogae.app)의 주요 화면을 차례로 열어 캡처한다.
# 사용: tools/compat/audit_walk.sh <serial> <app-locale> <font-scale> <out-dir> [landscape]
# 끝나면 글자 크기·방향을 원래대로 돌린다. 공간 앱은 열지 않는다(로그인 없음).
set -u
D=$1; L=$2; F=$3; OUT=$4; LAND=${5:-}
P=kr.yeoreogae.app
cd ${0:A:h}/../..
T() { python3 -I tools/store/tap_text.py $D "$@" >/dev/null || echo "  (not found: $1)"; sleep 2; }
S() { adb -s $D exec-out screencap -p > $OUT/$1.png; }
BACK() { adb -s $D shell input keyevent BACK; sleep 1.5; }
UP() { adb -s $D shell input swipe 540 1800 540 700 400; sleep 1.2; }
mkdir -p $OUT
adb -s $D shell settings put system font_scale $F
if [[ -n $LAND ]]; then adb -s $D shell settings put system accelerometer_rotation 0; adb -s $D shell settings put system user_rotation 1; fi
adb -s $D shell cmd locale set-app-locales $P --locales $L
adb -s $D logcat -c
adb -s $D shell am force-stop $P
adb -s $D shell am start -W -n $P/kr.yeoreogae.ui.MainActivity >/dev/null; sleep 2
S 01_home; UP; S 02_home_scroll; UP; S 03_home_scroll2
adb -s $D shell am force-stop $P; adb -s $D shell am start -W -n $P/kr.yeoreogae.ui.MainActivity >/dev/null; sleep 2
T "$(grep -h 'name="home_space_menu"' app/src/main/res/values-${L%%-*}/strings_home.xml | sed -E 's/.*>(.*)<.*/\1/; s/%1\$s/Work/')"; S 04_space_sheet; UP; S 05_space_sheet2; BACK
T "$NEWSPACE"; S 06_add; BACK
ST() { adb -s $D shell am force-stop $P; adb -s $D shell am start -W -n $P/kr.yeoreogae.ui.MainActivity >/dev/null; sleep 2; T "$SETTINGS"; }
ST; S 07_settings; UP; S 08_settings2; UP; S 09_settings3; UP; S 10_settings4
ST; T "$NOTIFY" 0 --scroll; S 11_notify; UP; S 12_notify2
ST; T "$STORAGE" 0 --scroll; sleep 3; S 13_storage
ST; T "$LINKS" 0 --scroll; S 14_links
ST; T "$BACKUP" 0 --scroll; S 15_backup
ST; T "$FAQ" 0 --scroll; S 16_faq; UP; S 17_faq2
ST; T "$ERRLOG" 0 --scroll; sleep 3; S 18_errlog
adb -s $D logcat -d -b crash > $OUT/crash.txt
adb -s $D logcat -d '*:E' | grep -iE 'yeoreogae|AndroidRuntime|FATAL' | grep -v 'chatty' | tail -40 > $OUT/errors.txt
adb -s $D shell settings put system font_scale 1.0
if [[ -n $LAND ]]; then adb -s $D shell settings put system user_rotation 0; fi
adb -s $D shell cmd locale set-app-locales $P --locales '""'
adb -s $D shell input keyevent HOME
echo "done $OUT; crash lines: $(wc -l < $OUT/crash.txt)"
