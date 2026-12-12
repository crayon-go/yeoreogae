#!/bin/zsh
# 2026-12-13 스토어 링크로 연 공간 앱의 uid 확인: 공간(user U)의 삼성 인터넷에서 링크 시험 페이지의 1번(market://)을 눌러
# 같은 공간의 피클을 열고, 피클 프로세스의 'callingUid mapping'(Binder.getCallingUid) 과 PlayCore 'UID'(Process.myUid) 를 비교.
# 둘이 다르면 FirebaseMessaging 이 "Binding only allowed within app" 으로 죽을 수 있다.
# usage: uid_test.sh [user]   (개인용 debug 빌드, 원본 앱은 실행하지 않음, 로그인 안 함)
D=emulator-5556; U=${1:-1}; H=${0:A:h}
op() {
  local k r
  adb -s $D logcat -c
  adb -s $D shell am start -n kr.yeoreogae.app/kr.yeoreogae.debug.EngineTestActivity --es op $1 --es pkg $2 --ei user $U >/dev/null
  for k in $(seq 1 90); do r=$(adb -s $D logcat -d -s YrgEngineTest:I | grep "op=$1 pkg=$2" | tail -1); [[ -n $r ]] && break; sleep 1; done
  echo "$1 $2 -> ${r##*: }"
}
pgrep -f "http.server 8765" >/dev/null || (cd $H && python3 -m http.server 8765 >/dev/null 2>&1 &)
adb -s $D reverse tcp:8765 tcp:8765 >/dev/null
op install com.sec.android.app.sbrowser
op install com.pickle.client
op stop com.pickle.client
op stop com.sec.android.app.sbrowser
op launch com.sec.android.app.sbrowser
sleep 8
echo "삼성 인터넷 첫 화면을 넘기고 http://localhost:8765/ 를 연 뒤 tap 하세요 (자동: 주소창 입력 시도)"
