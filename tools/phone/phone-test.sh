#!/bin/zsh
# 실기기(사용자 폰) 시험 도우미. 맥북에 USB(또는 무선 디버깅)로 연결한 뒤 쓴다. 할 일 목록: tools/phone/README.md
#
# usage: phone-test.sh <op> [args]
#   devices              연결된 폰 확인 (에뮬레이터 제외)
#   install [apk]        개인용 판 설치 (기본: 방금 빌드한 personal release, 공간은 그대로 남음)
#   build-install        개인용 판을 빌드해서 바로 설치
#   watch <name>         기록 모으기 시작 (Ctrl-C 로 멈춤). tools/phone/logs/<name>.log
#   check [name]         모은 기록(없으면 지금 폰 기록)에서 크래시·푸시 넘겨 주기·uid 매핑만 뽑기
#   notifs               지금 떠 있는 알림의 '앱·공간'만 (내용은 안 봄)
#   battery              여러개의 배터리 제한 상태
#
# 개인 정보: 알림·화면 내용은 출력하지 않는다. 기록 파일(logs/)은 git 에 올리지 않는다(.gitignore).
set -u
here=${0:A:h}; root=${here:h:h}
PKG=${PKG:-kr.yeoreogae.app}
mkdir -p $here/logs

phone() {
  local s=$(adb devices | awk 'NR>1 && $2=="device" && $1 !~ /^emulator-/ {print $1}' | head -1)
  [[ -z $s ]] && { echo "폰이 연결돼 있지 않음 (USB 디버깅 허용 확인)" >&2; exit 1; }
  echo $s
}

case ${1:-} in
  devices)
    adb devices -l | grep -v emulator ;;
  install)
    S=$(phone); apk=${2:-$root/app/build/outputs/apk/personal/release/yeoreogae-personal-release.apk}
    echo "install $apk -> $S"; adb -s $S install -r "$apk" | tail -1 ;;
  build-install)
    (cd $root && ./gradlew -q :app:assemblePersonalRelease) && $0 install ;;
  watch)
    S=$(phone); out=$here/logs/${2:-session}.log
    adb -s $S logcat -c; echo "기록 중 -> $out (Ctrl-C 로 멈춤)"
    adb -s $S logcat -v threadtime > $out ;;
  check)
    if [[ -n ${2:-} ]]; then src=$here/logs/$2.log; cat_src=(cat $src)
    else S=$(phone); cat_src=(adb -s $S logcat -d -v threadtime); fi
    echo "== 크래시 (앱 이름·원인 줄만)"
    $cat_src | grep -E "Fatal signal|Abort message|Cause: |FATAL EXCEPTION|AndroidRuntime: Process:|Caused by:|ANR in" | cut -c1-220 | head -40
    echo "== uid 매핑 (공간마다 '-> 숫자', 'after hook = 공간 uid' 면 정상)"
    $cat_src | grep -E "callingUid mapping|getCallingUid after hook" | cut -c1-160 | tail -12
    echo "== 푸시 넘겨 주기 (PushRelay)"
    $cat_src | grep -E " PushRelay" | cut -c1-200 | tail -30
    echo "== GMS 거절"
    $cat_src | grep -E "Invalid caller" | cut -c1-160 | tail -5 ;;
  notifs)
    S=$(phone)
    # NotificationRecord 줄: 앱 패키지·id·tag 만 (제목·본문은 안 봄). 공간 알림은 여러개 패키지로 뜬다
    adb -s $S shell dumpsys notification | grep -E "^\s+NotificationRecord\(" | sed -E 's/.*pkg=([^ ]+) user=[^ ]+ id=([0-9-]+) tag=([^ ]*).*/\1  id=\2  tag=\3/' | head -30 ;;
  battery)
    S=$(phone); uid=$(adb -s $S shell dumpsys package $PKG | grep -m1 -oE "userId=[0-9]+" | cut -d= -f2)
    adb -s $S shell cmd appops get $PKG RUN_ANY_IN_BACKGROUND
    adb -s $S shell dumpsys deviceidle whitelist | grep -q $PKG && echo "배터리 최적화 예외: 예" || echo "배터리 최적화 예외: 아니오 (설정 → 앱 → 여러개 → 배터리 → 제한 없음)"
    adb -s $S shell am get-standby-bucket $PKG | sed 's/^/standby bucket: /' ;;
  *)
    sed -n 2,12p $0 ;;
esac
