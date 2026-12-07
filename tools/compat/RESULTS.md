# 인기 앱 호환성 점검 결과

에뮬레이터(emulator-5556, Android 16 / Google Play), 개인용 debug 빌드, `run.sh` 로 실행 → 20초 뒤 화면 확인.
화면은 `shots/<패키지>.png`.

## 2026-12-07

| 앱 | 패키지 | 결과 | 비고 |
|---|---|---|---|
| 카카오톡 | com.kakao.talk | ✅ 첫 화면 | 고침 전: GMS `Unknown calling package name` 으로 시작하자마자 종료 |
| 인스타그램 | com.instagram.android | ✅ 첫 화면 | |
| 네이버 | com.nhn.android.search | ✅ 첫 화면 | |
| 텔레그램 | org.telegram.messenger | ✅ 첫 화면 | |
| 디스코드 | com.discord | ✅ 첫 화면 | |
| X | com.twitter.android | ✅ 첫 화면 | 고침 전: GMS 크래시 |
| 스레드 | com.instagram.barcelona | ✅ 첫 화면 | |
| 쿠팡 | com.coupang.mobile | ✅ 첫 화면(언어 선택) | 고침 전: GMS 크래시 → 꺼진 activity-alias 로 열림 → getCallingActivity 무한 재시작 |
| 당근 | com.towneers.www | ❌ 앱이 스스로 종료 | "A security threat has been detected" — 앱 자체 보안 검사. 우회하지 않음 |
| 배달의민족 | com.sampleapp | ❌ 앱이 스스로 종료 | "App tampering attempt detected" — 앱 자체 보안 검사. 우회하지 않음 |
| 토스 | viva.republica.toss | ❌ 앱이 스스로 종료 | 금융 앱 보안 모듈(:gt_svc). 우회하지 않음 |
| 유튜브 | com.google.android.youtube | ❌ 앱이 스스로 종료 | "Failed to fetch kids onboarding status" — 구글 계정 필요 |
| 라인 | jp.naver.line.android | ⚠️ 백그라운드 스레드 NPE | 화면은 뜸. 원인 미확인 |
| 틱톡 | com.zhiliaoapp.musically | — | 에뮬레이터 스토어에서 설치 불가 |

### 엔진 수정 (이번 점검으로)
1. **GMS 패키지명** (`GmsBrokerBinder`, `ServiceConnectionDelegate.createGmsProxy`):
   공간에 없는 진짜 GMS 에 바인드한 연결의 바인더를 감싸, `GetServiceRequest.callingPackage` 를 호스트로 바꿔 보낸다.
2. **컴포넌트 켜짐/꺼짐** (`ComponentStates`): `setComponentEnabledSetting(s)` 저장, `getComponentEnabledSetting` 응답,
   꺼진 컴포넌트(매니페스트 `enabled=false` 포함)는 암시적 인텐트 조회에서 뺀다 → 런처 alias 를 바꾸는 앱이 맞는 alias 로 열림.
3. **getCallingActivity / getCallingPackage**: 결과를 바라고(requestCode ≥ 0) 연 게 아니면 null (원래는 가짜 값을 돌려줘
   "누가 날 불렀으면 새 태스크로 다시 연다" 는 앱이 무한 반복).
4. **권한 없는 GMS/GSF 프로바이더**: SecurityException 이면 null(없음)로 돌려 앱이 기본값으로 계속 가게.
5. **MediaRouter**: 모든 호출의 패키지명을 호스트로 (`getSystemRoutes` SecurityException).
6. **동적 수신기 완료 (Android 14+)**: `InnerReceiver.performReceive` 를 새 형식(10·11개 인자)으로 불러 순서 방송·
   SCREEN_ON/OFF 의 완료를 제대로 알린다 (원래는 '이미 끝남'으로 처리돼 공간 앱이 ANR).
7. **정적 수신기 완료**: 공간 앱의 `PendingResult.finish()` 를 가로채 `:black` 이 대신 끝낸다. 바로 끝내든 `goAsync()`
   뒤에 끝내든 같은 길이고, 그 전에 공간 앱이 죽으면 `:black` 의 9초 타임아웃이 끝낸다
   (원래는 인스타그램처럼 1초마다 방송을 받는 앱을 종료하면 완료가 사라져 60초 뒤 `:black` 이 ANR 로 죽고 모든 공간이 멈췄다).
8. **크래시 처리**: 공간 앱이 죽을 때 원래 기본 처리기로 넘긴다 (원래는 SIGKILL 로 죽어 시스템이 '프로세스 사망'으로 보고
   맨 위 화면을 2초마다 다시 열었다).

회귀 점검(위 8개 정상 앱, 실행·종료 반복 후 70초 대기): 모두 첫 화면, 크래시·ANR 없음.

### 남은 것 (알림·백그라운드와 관련)
- `JobScheduler.schedule` 이 `uid … cannot schedule job in <공간 앱>` 으로 실패 → WorkManager 작업이 안 돈다. 푸시·백그라운드 동기화 점검 때 같이 볼 것.
