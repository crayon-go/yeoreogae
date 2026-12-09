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

## 3. 끝나고
- [ ] 결과를 `tools/compat/RESULTS.md` 에 적고, 고칠 게 없으면 1.4.3 (17) Play 빌드에 넣기 (`store/listing.md` 출시 노트, 설명의 '푸시 알림 제한' 문장 수정 검토)
