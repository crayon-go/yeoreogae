# 실기기 시험 목록 (폰을 맥북에 연결했을 때)

연결: 개발자 옵션 → USB 디버깅 켜고 USB-C 로 연결 → 폰에서 "이 컴퓨터에서 항상 허용".
도우미: `tools/phone/phone-test.sh` (`devices`, `install`, `build-install`, `watch`, `check`, `notifs`, `battery`).
알림·대화 내용은 출력하거나 저장하지 않는다. `logs/` 는 git 에 올리지 않는다.

## 0. 준비 (5분)
- [ ] `phone-test.sh devices` 에 폰이 보임
- [ ] `phone-test.sh build-install`: 최신 개인용 판 설치 (공간은 남음)
- [ ] `phone-test.sh battery`: 여러개가 배터리 최적화 예외인지. 아니면 사용자에게 '제한 없음' 부탁 (삼성 '잠자는 앱'이면 푸시가 못 옴)

## 1. 카카오톡 공간 강제 종료 (eaa7ac0 getCallingUid 후킹 수정)
- [ ] `watch kakao-crash` 켜 두고 사용자가 카카오톡 공간을 10분쯤 평소처럼 사용 (채팅방 열기, 사진 보기, 나갔다 들어오기)
- [ ] `check kakao-crash`: `Fatal signal`·`Abort message` 가 없어야 함. uid 매핑 줄은 `-> 숫자` 로 나와야 함
- 전에 난 것: 12-08 SIGABRT `existing_entry_point != nullptr`, 12-09 SIGSEGV `Binder.execTransactInternal` (둘 다 `NativeCore.getCallingUid` 경유)

## 2. 푸시 넘겨 주기 (b8e5220 PushRelayReceiver)
- [ ] `watch push` 켜고, 카카오톡 공간을 홈으로 나가 둔 상태에서 다른 계정이 그 공간 계정에 1:1 메시지 → 알림이 뜨는지
- [ ] 같은 시험을 공간 카카오톡을 ⋯ → 강제 종료한 뒤에도
- [ ] `check push`: `PushRelay: push from=…` → `-> com.kakao.talk (space N)` 이 메시지마다 한 번씩. 안 뜬 메시지는 이 줄 자체가 없는지(= GMS 가 여러개로 안 보냄: 배터리·토큰 문제) 아니면 전달 실패 줄이 있는지
- [ ] `notifs`: 알림이 어느 앱 이름으로 떴는지 (공간 알림 = 여러개 패키지, 원본 카카오톡 알림 = com.kakao.talk)
- [ ] **원본 앱에도 떴다는 것 확인**: 원본 카카오톡과 공간 카카오톡이 다른 계정일 때, 공간 계정 앞 1:1 메시지가 원본에도 뜨는지. 뜬다면 그때 `notifs` 로 어느 패키지가 띄웠는지 보고 원인 찾기
- [ ] (되면) 같은 앱 공간 2개: 한쪽 계정 앞 메시지가 다른 공간에도 뜨는지 (지금은 같은 sender 의 공간 모두에게 넘김)
- [ ] (되면) 텔레그램·디스코드 공간도 같은 방법

## 2b. 다음 판 변경 확인 (store/IMPROVEMENTS.md)
- [ ] **업데이트 직후 첫 실행**: 시작 화면에서 멈추거나 '응답 없음'이 뜨지 않는지 (C12, 엔진 서버 연결을 첫 화면 뒤로 미룸). `adb logcat | grep -E "engine connected|timeout publishing|ANR"`
- [ ] **큰 글꼴(설정 → 글꼴 크기 최대)**: 여러개를 10번쯤 껐다 켜기 → 시작 화면에서 멈추지 않는지. 에뮬레이터에서 드물게 `Window couldn't find content container view` 로 죽었고, 엔진 오류 처리기가 프로세스를 안 죽여 시작 화면에 갇혔다 (지금은 종료되게 고침. 재발하면 `tools/compat/launch_stress.sh` 로 횟수 세기)
- [ ] 큰 글꼴에서 홈·새 공간·공간 메뉴 화면 글자 잘림 (번호 배지, 최근 공간 이름 두 줄)
- [ ] **처음 설치 흐름**: 동의 → 빈 홈의 '바로 만들기' → 알림 이유 안내 → 시스템 알림 권한 → 첫 공간이 바로 열리는지
- [ ] **알림 받는 시간**: 카카오톡 공간을 '지금 시각이 빠지는' 시간으로 정하고 메시지 → 알림이 안 뜨는지, 시간 안으로 바꾸면 뜨는지
- [ ] **여러개 잠금**·'다시 잠그기 바로': 홈 → 공간 → 돌아오기 때 확인이 매번 뜨는지, 지문으로 풀리는지
- [ ] **잠근 공간 알림**: 잠금 화면에서 공간 이름 + '새 알림'만 보이는지 (중요도 높은 카카오톡 메시지 알림으로)

## 3. 끝나고
- [ ] 결과를 `tools/compat/RESULTS.md` 에 적고, 고칠 게 없으면 1.4.3 (17) Play 빌드에 넣기 (`store/listing.md` 출시 노트, 설명의 '푸시 알림 제한' 문장 수정 검토)
