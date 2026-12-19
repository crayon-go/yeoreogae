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
| 라인 | jp.naver.line.android | ✅ 첫 화면 (2026-12-08) | 고침 전: getPackageInfo(자기).splitNames 가 null → 백그라운드 NPE |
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

9. **백그라운드 작업 (Android 14+)** (`JobNs`, `ProxyJobForwarder`): 원래는 `IJobScheduler.schedule(namespace, JobInfo)`
   새 형식을 몰라 공간 앱 서비스 그대로 올려 시스템이 `uid … cannot schedule job` 으로 모두 거절했다 (WorkManager 작업 0개).
   이제 공간마다 시스템 네임스페이스(`yrg|<user>|<pkg>[|원래]`)를 나눠 작업 번호가 안 겹치고, 서비스는 :black 의
   `ProxyJobForwarder` 로 바꿔 실행 때 그 공간 프로세스(없으면 띄움)의 JobService 로 그대로 넘긴다.
   얼려진(캐시) 공간 프로세스는 작업 동안 붙잡아(bind) 깨운다. 조회·취소도 그 공간 것만 보이게, 공간을 지우면 작업도 취소.
   확인: X·인스타그램·쿠팡·디스코드·텔레그램 작업이 시스템에 올라가고, 강제 실행 시 공간 앱이 직접 끝냄 (얼려진 상태 포함).
10. **대상 지정 방송**: 컴포넌트 지정·액션 없는 공간 방송을 엔진 전용 액션으로 보낸다. 원래는 액션 없이 호스트로 보내
    호스트의 모든 매니페스트 수신기(WorkManager 진단 수신기)가 받아, 인스타그램이 떠 있으면 호스트 작업이 1초마다 돌았다.
11. **화면 되살리기** (`HCallbackProxy`): 공간 프로세스가 죽은 뒤 최근 앱에서 다시 열면 원래는 늘 첫 화면(런처)으로 바꿔
    열면서 원래 화면의 저장 상태를 넘겨, 카카오톡이 로그인 화면 프래그먼트를 첫 화면에 되살리다 죽었다
    (`NoSuchMethodException: auth.k.<init>`). 이제 원래 화면을 되살리고, 모를 때만 첫 화면 + 저장 상태 버림.
    확인: 카카오톡 로그인 화면 → 홈 → 프로세스 kill → 최근 앱에서 열기 → 같은 화면, 뒤로 가기도 정상 (2026-12-08).
12. **포그라운드 서비스** (`ServiceForeground`, `ProxyService`): 공간 앱 서비스는 가상 토큰이라 startForeground 가 무시돼
    화면을 끄면 음악·업로드가 곧 멈췄다. 이제 그 공간 프로세스의 스텁 서비스가 대신 포그라운드가 된다 (데이터 동기화·미디어 재생만,
    알림 채널·id 는 일반 알림 규칙 그대로). 확인: `tools/demo-apps` fgs 시험 앱 — 종류 지정(미디어·데이터)·종류 안 줌 모두 실제
    포그라운드, 홈으로 가도 계속 돌고(5초마다 기록), stopForeground·stopSelf 하면 해제. 9개 앱 회귀 정상 (2026-12-08).
    실제 음악 앱으로는 아직 확인 못 함 (에뮬레이터에 없음).
13. **Android 17 서비스 연결** (`ServiceConnectionDelegate`): Android 17 은 `IServiceConnection.connected` 가 4개 인자(세션 추가)인데
    엔진이 예전 3개 인자로 리플렉션 호출해 조용히 실패 → 공간 안·엔진의 bindService 가 연결되지 않았다
    (카카오맵 로그인 창이 빈 채로 멈춤, GMS 위치 정확도 창도 안 뜸). 새 형식 그대로 원래 연결에 보낸다.
    확인: 카카오맵 → 카카오톡 계정 서비스 연결됨, GMS 위치 정확도 창 표시, 10개 앱 회귀 정상 (2026-12-08, API 37 에뮬레이터).

### 공간 안 로그인 (2026-12-08 조사)
- **구글 로그인**(Credential Manager / Google 로그인): 계정 선택 창은 뜨지만 '여러개(Yeoreogae)로 계속'으로 표시된다. 구글이 요청한 앱의
  패키지·서명을 확인하므로 공간 앱 이름으로 토큰을 받으려면 다른 앱 행세를 해야 함 → **지원하지 않음** (우회하지 않는다는 원칙).
  실제 계정으로 누르지 않음.
- **카카오 로그인 — 카카오톡으로 로그인**: 같은 공간에 카카오톡이 있으면 공간 카카오톡 계정 서비스(SSO)로 이어진다.
  예전엔 Android 14+ 에서 카카오톡 계정 서비스가 'ACCOUNT_MANAGER 권한 없음'으로 거부해 시트가 어두운 채 멈췄다
  → checkPermissionForDevice 에서 ACCOUNT_MANAGER 허용 (2026-12-08 고침, 공간 카카오톡 → 로그인 안 돼 있으면 웹 로그인으로 넘어감 확인).
  공간에 카카오톡이 없으면: 예전엔 다른 공간의 카카오톡을 반쪽으로 찾아 카카오 SDK 가 NPE 로 죽었다 → 이 공간에 없는 앱은
  조회 결과에서 빼고(ComponentResolver), 계정 서비스도 이 공간에 설치된 것만 띄운다.
- **카카오 계정 웹 로그인**: Chrome 맞춤 탭에서 '계속하기' 를 누르면 돌아오는 주소(kakao<앱키>://oauth)를 받을 앱이 공간 밖에 없어 멈췄다
  → 돌아올 주소(redirect_uri)를 공간 앱이 받는 웹 로그인은 여러개 로그인 창(OAuthLoginActivity, WebView)에서 열고, 그 주소로
  이동하면 공간 안 앱에 바로 넘긴다. 쿠키는 공간마다 따로(WebView 프로필). 에뮬레이터에서 실제 서버 응답
  (prompt=none → login_required 로 되돌림)이 공간 카카오맵에 전달되고, 닫기(취소)도 정상임을 확인. 실제 계정 로그인은 실기기 확인 필요.
  구글(google.com)은 WebView 로그인을 막으므로 대상 아님.
  실기기 1차: '계속하기' 뒤 카카오맵으로 돌아오지만 로그인 안 됨 → 원인: Android 12+ 에서 엔진의 새 인텐트 전달
  (handleNewIntent)이 옛 메서드 모양만 찾아 **singleTask/singleTop 화면에 새 인텐트가 조용히 버려졌음** (모든 앱 공통 문제).
  ActivityThread.handleNewIntent(ActivityClientRecord, List) 로 전달하도록 고침 + 로그인 창은 전달 뒤 0.6초 있다 닫음.
  에뮬레이터: 서버 오류 응답에 카카오맵이 '인증에 실패했습니다' 로 반응 (= 결과가 SDK 까지 감).
  **실기기 2차(2026-12-08, 4200364): 공간 카카오맵 카카오계정 로그인 성공** (아이디·비밀번호 + 카카오톡 확인).

회귀 점검(위 8개 정상 앱, 실행·종료 반복 후 60~70초 대기): 모두 첫 화면, 크래시·ANR 없음.
2026-12-08 화면 되살리기 고친 뒤 9개(라인 포함) 다시 점검: 모두 첫 화면, 크래시 없음.

### 남은 것
- 푸시(FCM, 아직 직접 확인 안 함 — 추정): 공간 앱의 GMS 호출은 호스트 패키지로 바꿔 보내므로 FCM 등록도 호스트 이름으로 가고, 앱 서버가 보내는 푸시는 공간에 오지 않을 가능성이 높다 (앱이 직접 연결을
  유지하는 텔레그램 같은 앱은 앱이 떠 있는 동안 알림 가능). 공간에 GMS 를 따로 넣지 않는 한 근본 해결은 어렵다.
- Android 13 이하 작업은 예전 방식(프로세스 번호에 묶인 ProxyJobService$Pn) 그대로.

## 2026-12-09 푸시(FCM) 1차 조사 — Play debug 1.4.2, emulator-5556 (Android 17)

- 공간의 디스코드·텔레그램을 열면 GMS 가 FCM 토큰 요청을 거절: `W/GCM: Invalid caller: com.discord 10248 [service_id=457]`
  (요청에 적힌 패키지 = 공간 앱, 실제 호출 uid = 여러개). 디스코드 쪽 로그 `Fetching FCM registration token failed`.
  → **토큰 단계에서 실패 = 지금은 공간 앱에 FCM 푸시가 오지 않음** (앱이 떠 있는 동안 직접 연결로 받는 알림만 가능)
- GetServiceRequest 는 GmsBrokerBinder 가 이미 호스트 이름으로 바꾸는데(로그 `callingPackage -> host`), 토큰 요청은 다른 길(service 457)이라 안 바뀜
- 끝까지 되려면 세 단계가 다 돼야 함:
  1. 토큰 요청의 패키지를 호스트로 정직하게 보내기 (어느 필드인지 찾아야 함)
  2. FCM 서버가 '여러개 패키지·서명 + 공간 앱의 Firebase 프로젝트' 조합의 토큰을 내주는지 — 서버가 앱 등록 정보(패키지·서명)와 맞춰 보면 거절될 가능성 큼. 공간 앱인 척(패키지·서명 위장) 하는 것은 하지 않는다
  3. 토큰이 나와도 푸시는 여러개 패키지로 오므로, 여러개가 받아 보낸 사람(sender)·subtype 으로 맞는 공간에 나눠 줘야 함 (같은 앱 공간 여러 개 구분 필요)

### ① 결과 (같은 날)
- 거절 원인: firebase cloudmessaging 이 GMS 메신저(IMessenger)로 보내는 Message 의 Bundle `pkg` 에 공간 앱 패키지명을 넣음.
  `GmsBrokerBinder` 가 이 값을 호스트 이름으로 바꿔 보내게 함(정직하게 실제 호출자 이름) → `Invalid caller` 없어짐
- **FCM 서버가 토큰을 내줌**: 공간 텔레그램·디스코드의 `com.google.android.gms.appid.xml` 에 토큰 저장됨(②도 통과)
- 하지만 이 토큰은 여러개 패키지 앞으로 등록된 것이라, 푸시가 오면 GMS 는 `com.mintchoco.yeoreogae` 로 c2dm RECEIVE 방송을 보낸다.
  여러개에 그걸 받을 수신기가 없어 아직은 버려짐 → **③(받아서 맞는 공간에 나눠 주기)을 해야 실제 알림이 뜸**
- ③에서 풀 문제: 같은 앱 공간이 여럿이면 같은 sender 로 등록돼 토큰이 같을 수 있음(공간 구분), 방송 권한(c2dm.permission.SEND),
  공간 앱의 FirebaseMessagingService/수신기 깨우기

### ③ 결과 (같은 날) — 푸시 넘겨 주기
- `PushRelayReceiver`(엔진 :black, `c2dm.permission.SEND` 로 보호 = GMS 만 보낼 수 있음): 호스트로 온 c2dm RECEIVE 방송을 받아
  보낸 사람 번호(`from` / `google.c.sender.id`)로 그 sender 를 등록한 공간(`appid.xml` 의 `|T|<sender>|`)을 찾고, 공간 프로세스를
  띄워 공간 앱 자신의 수신기(FirebaseInstanceIdReceiver)로 같은 인텐트를 보낸다. 알림은 공간 앱이 만든다
- 같은 앱 공간이 여럿이면 받은 방송에는 토큰이 없어 어느 공간 몫인지 모르므로 **그 sender 의 공간 모두에게** 보낸다
  (앱 서버가 보낸 메시지 내용으로 공간 앱이 자기 것인지 거르는 경우가 많음 — 실기기에서 확인할 것)
- 풀었던 문제: 공간 프로세스가 백그라운드에서 얼어 있으면(cached app freezer) 전달이 DeadObject 로 실패 → 전달하는 동안 그 프로세스의
  프로바이더 연결을 잡아 시스템이 녹이게 함. (`call()` 은 공간 프로세스가 호출 uid 를 공간 앱 것으로 보여 AttributionSource 검사에 걸려서 쓰지 않음)
  기록만 남고 죽은 프로세스는 지우고 다시 띄움
- 에뮬레이터 시험(권한을 잠시 빼고 adb 로 가짜 푸시, 텔레그램 공간 2개): 앱이 꺼져 있을 때·백그라운드에 90초 둔 뒤 모두 두 공간에 알림 뜸.
  권한을 되돌린 뒤 adb 가짜 푸시는 막힘
- 남은 확인: 실기기에서 실제 서버 푸시(텔레그램·디스코드 메시지)가 오는지. 토큰을 서버에 다시 올리려면 공간 앱을 한 번 열어야 할 수 있음
- **실기기 확인 (2026-12-09, 사용자 폰, 개인용 판 pushrelay)**: 공간 카카오톡에 실제 메시지 푸시 알림이 잘 옴
- 실기기 카카오톡 공간이 가끔 강제 종료 (사용자 오류 기록 2026-12-08 SIGABRT `existing_entry_point != nullptr`, 12-09 SIGSEGV `Binder.execTransactInternal`).
  둘 다 엔진의 `Binder.getCallingUid` 후킹 안: 이 함수는 @CriticalNative 라 그 안에서 Java 를 부르면 안 되는데 NativeCore.getCallingUid 로 되물었음
  → GC·스택 훑기와 겹칠 때만 죽음(가끔). **고침**: 프로세스 초기화 때 값(호스트 uid → callingBUid)을 네이티브에 넣고, 후킹은 정수 비교만.
  에뮬레이터: 후킹 뒤 getCallingUid = 10007(바뀐 값), 공간 4개 열기 정상. 실기기 재확인: `dist/yeoreogae-personal-1.4.2-uidfix.apk`

## 2026-12-09 해외 앱 — 개인용 debug (엔진 eaa7ac0), emulator-5556 (Android 17), 공간 user 20
| 앱 | 결과 |
|---|---|
| WhatsApp (com.whatsapp) | 첫 화면(Welcome, Agree and continue) 정상. 가입은 전화번호 인증이 필요해 여기까지 |
| Facebook (com.facebook.katana) | 첫 화면(Join Facebook) 정상 |
| Messenger (com.facebook.orca) | **고침**: 시작하자마자 꺼짐 → 원인 Credential Manager `getCredential` 이 `CREDENTIAL_MANAGER_SET_ALLOWED_PROVIDERS` 없다고 SecurityException. 메신저는 자기 매니페스트에 이 권한(normal)을 넣어 쓰는데 여러개엔 없었음 → 여러개 매니페스트에 추가 → 로그인 화면 정상 |
| Snapchat (com.snapchat.android) | 첫 화면(Continue with Google / Sign Up / Log In) 정상 |
| TikTok (한국: com.ss.android.ugc.trill) | 첫 화면(Videos to make your day) → Get started → 생일 입력(가입 시작) 화면까지 정상. 두 번째 실행 때 시작 화면에서 2분쯤 멈춘 적 한 번(그다음 실행은 정상, 첫 실행 자료 준비로 보임). 설치하려고 에뮬레이터에서 Pickle·sampleapp 를 지움(사용자 허락, 필요하면 다시 설치) |

> 앱 안 '새 공간 만들기' 목록의 '잘 돼요 / 안 열려요' 표시는 `app/src/main/java/kr/yeoreogae/data/Compat.kt` 에 손으로 옮겨 둔다. 여기 결과가 바뀌면 같이 고친다.

## 2026-12-10 크롬
| 앱 | 결과 |
|---|---|
| Chrome (com.android.chrome) | ❌ 공간에서 시작하자마자 종료: 네이티브 `SIGTRAP`(Chromium CHECK) in Thread-4. 링크 열기 '공간 만들기' 후보와 새 공간 목록에서 '안 열려요'로 표시 |

## 2026-12-11 추가 앱 + 다시 열기 — 개인용 debug (aef80c9, 1.4.4 와 같은 엔진), emulator-5554 (Android 16, API 36), 공간 user 30
- 이 에뮬레이터는 Play 스토어가 껍데기(1.8)라 스토어 설치가 안 됨 → 한국 앱(밴드·네이버 카페·지도·웹툰·카카오T·무신사 등)은 **못 함** (Play 스토어 있는 에뮬레이터에서 다음에).
  대신 공식 배포처 APK: F-Droid(7개, arm64 판 확인), Signal(signal.org, sha256 확인) + 이미 깔린 앱. APK 는 `tools/compat/apk/dl/` (git 제외)
- 시험 `tools/compat/run_reopen.sh <기기> <user> <패키지>...`: ① 실행 30초 ② 홈 → 최근 앱 맨 앞 카드 누르기 12초 ③ 엔진 강제 종료(공간 ⋯ → 강제 종료와 같은 길) → 다시 실행 15초. 화면 `apk/shots/<패키지>-N.png`

| 앱 | ① 실행 | ② 최근 앱에서 다시 | ③ 강제 종료 뒤 다시 | 비고 |
|---|---|---|---|---|
| 모두의 구내식당 (com.mintchoco.cafeteria, Flutter debug·테스트 광고) | ✅ 목록 화면 | ✅ | ❌ 아래 공통 문제 | |
| 너와 나의 운세 (com.mintchoco.neowana, Flutter debug·테스트 광고) | ✅ 생년월일 입력 | ✅ | ❌ 공통 | |
| 카카오톡 (회귀) | ✅ 기기 선택 화면 | ✅ | ❌ 공통 | |
| Signal (org.thoughtcrime.securesms) | ✅ 시작 화면 | ✅ | ❌ 공통 | 가입은 전화번호 필요 |
| Element (im.vector.app, Matrix 메신저) | ✅ 시작 화면 | ✅ | ✅ | |
| Thunderbird (net.thunderbird.android) | ✅ 시작 화면 | ✅ | ❌ 공통 | |
| Organic Maps (app.organicmaps) | ✅ 위치 권한 창 ('Multi Apps' 이름으로) | ✅ | ❌ 공통 | |
| VLC (org.videolan.vlc) | ✅ 환영 화면 | ✅ | ❌ 공통 | |
| AntennaPod (de.danoeh.antennapod) | ✅ 홈 | ✅ | ❌ 공통 | |
| Fossify Notes (org.fossify.notes) | ✅ | ✅ | ❌ 공통 | |
| Wikipedia (org.wikipedia) | ✅ 시작 화면 | ✅ | ❌ 공통 | |
| **Firefox** (org.mozilla.fennec_fdroid) | ❌ 열리자마자 꺼짐 | — | — | 아래 |

### ❌ 공통: 강제 종료한 공간을 다시 열면 첫 번째는 안 열림 (엔진, 고칠 수 있음)
- 11개 중 10개에서 같음 (데모 메모 앱도 같음). 공간 ⋯ → 강제 종료 → 바로 다시 열기 → 시작 화면이 잠깐 뜨고 **홈으로 돌아감**(또는 검은 화면). 한 번 더 열면 정상.
- 시스템이 남아 있던 공간 화면(ProxyActivity$Pn)을 띄우려고 프록시 프로세스를 직접 시작(`Start proc … :p1 for next-top-activity`)하고, 그 프로세스가 엔진 초기화 직후 2번 연달아 죽음:
  `NullPointerException: Attempt to read from field 'android.os.Bundle android.content.pm.PackageItemInfo.metaData' on a null object reference in method 'void android.app.ActivityThread.handleBindApplication(…)'` (ActivityThread.java:7857, 여러개 `YeoreogaeApp.attachBaseContext` → `BlackBoxCore.doAttachBaseContext` 뒤)
- 짐작: 엔진이 띄운 게 아닌(시스템이 띄운) 프록시 프로세스에서, 엔진 후킹이 깔린 뒤 시스템 `handleBindApplication` 이 호스트 앱 정보를 다시 조회할 때 null 이 돌아옴(패키지 관리자 후킹이 공간 앱 설정 없는 프로세스에서 null). 강제 종료가 프로세스 기록은 지우지만 최근 앱의 공간 화면은 남겨, 다시 열 때 이 길로 들어감. 1.4.4 Play 판·실기기에서도 같은지 확인 필요
- 최근 앱에서 그냥 다시 열기(②, 프로세스 살아 있음)는 모두 정상

### ❌ Firefox (Gecko) — 엔진, 고칠 수 있음
- `SecurityException: Package org.mozilla.fennec_fdroid does not belong to 10231` at `IRoleManager.isRoleHeldAsUser` ← `RoleManager.isRoleHeld` ← `Browsers.isDefaultBrowser` (시작 직후). RoleManager 호출의 패키지명을 안 바꿔서. 메인 스레드에서 `Unable to pause activity` 로 죽음
- 같이 난 것: Firefox `:crashReportingProcess` 가 `ProxyService$P4` 시작 때 `ClassCastException: android.app.ContextImpl cannot be cast to android.app.Application` → `Unable to makeApplication - all fallback attempts failed`
- **더 큰 문제**: 그 직후 **`ANR in kr.yeoreogae.app:black` — Reason: No response to onStartJob** (`yrg|30|org.mozilla.fennec_fdroid|androidx.work.systemjobscheduler`). ProxyJobForwarder 가 대상 프로세스를 못 찾고(`no target for job 1`) 늦게 답해 :black 이 ANR → 모든 공간이 멈출 수 있음. 대상이 없으면 바로 jobFinished(…, false) 로 답하게 고쳐야 함
- 크롬(Chromium, 12-10)에 이어 Firefox 도 안 됨 → 공간 안 브라우저는 아직 없음. 앱 목록의 '안 열려요' 표시(`app/src/main/java/kr/yeoreogae/data/Compat.kt`)에 Firefox 추가 필요

### 고침 (2026-12-11, 같은 날)
- **강제 종료 뒤 첫 열기 실패 → 고침** (`BPackageManagerService.getApplicationInfo/getPackageInfo`): 프록시 프로세스가 아직 공간에 안 붙은 상태(사용자 0)에서 여러개 자신의 정보를 물으면 사용자 확인에 걸려 null. 시스템 `handleBindApplication` 의 글꼴 미리 읽기(`getApplicationInfo(GET_META_DATA).metaData`, framework.jar 를 dexdump 해 7857행 확인)가 NPE. 호스트 패키지는 사용자 확인보다 먼저 답하게 함. 다시 시험: 데모 메모·VLC·Signal·Wikipedia·카카오톡·Firefox 모두 ③ 첫 번째에 열림
- **:black ANR (onStartJob 무응답) → 고침** (`ProxyJobForwarder`): 넘길 곳 찾기(공간 프로세스 띄우기)를 5초 한도로. 넘으면 이번 작업은 '진행 안 함'으로 답하고 띄우기는 뒤에서 계속. Firefox 다시 시험 때 `route timeout` 1번 → ANR 없음
- **Firefox → ✅ 첫 화면 (Welcome to Fennec)** (`IRoleManagerProxy` 새로 추가): 공간 앱의 `isRoleHeldAsUser(역할, 자기 패키지)` 는 '아니요'로 답함 (공간 앱은 기본 브라우저 등 시스템 역할을 가질 수 없음). 그래서 '안 열려요' 목록에 넣지 않음. 페이지 열기는 아직 안 해 봄(Gecko 하위 프로세스 `:crashReportingProcess` ClassCastException 은 남아 있을 수 있음)

## 2026-12-11 한국 앱 (emulator-5556, HEAD 3ca7c1c — 엔진 0eb4587·2e1fc9b·1c52b7d 포함) — 개인용 debug, 공간 user 30
- Play 스토어(이미 로그인된 에뮬레이터)에서 원본 설치 → `run_reopen.sh` 3단계 → 공간·원본 삭제. 설치 자동화: `tools/compat/ps_install.sh <기기> <패키지>` (로그인·결제는 안 함)
- 로그인은 안 함. 로그인·약관·권한 안내 화면까지 뜨면 ✅
- ①은 실행 30초 뒤, ②는 최근 앱에서 다시 열기, ③은 엔진 강제 종료 뒤 다시 열기

| 앱 | ① 실행 | ② 최근 앱 | ③ 강제 종료 뒤 | 비고 |
|---|---|---|---|---|
| 밴드 (com.nhn.android.band) | ✅ 시작 화면 | ✅ | ✅ | |
| **네이버 카페** (com.nhn.android.navercafe) | ❌ 검은 화면 | ❌ | ❌ | 아래. 엔진 의심 |
| 네이버 지도 (com.nhn.android.nmap) | ✅ 약관 동의 | ✅ | ✅ | |
| 네이버 웹툰 (com.nhn.android.webtoon) | ✅ 홈 (목록·그림) | ✅ | ✅ | |
| 네이버 블로그 (com.nhn.android.blog) | ✅ 네이버 로그인 | ✅ | ⚠ 열리자마자 꺼짐 | 아래 |
| 카카오T (com.kakao.taxi) | ✅ 권한 안내 | ✅ | ✅ | |
| 에브리타임 (com.everytime.v2) | ✅ 학교 지역 선택 | ✅ | ✅ | 뒤쪽 스레드 오류 있음(아래), 화면은 정상 |
| **무신사** (com.musinsa.store) | ❌ 앱이 스스로 종료 (보안 검사) | ❌ | ❌ | 아래. 우회하지 않음 |
| 오늘의집 (net.bucketplace) | ✅ 로그인 화면 | ✅ | ✅ | |
| 11번가 (com.elevenst) | ✅ 홈 + 권한 안내 | ✅ | ✅ | |
| G마켓 (com.ebay.kr.gmarket) | ✅ 권한 안내 | ✅ | ✅ 홈 | |
| 지그재그 (com.croquis.zigzag) | ⚠ 30초에 검은 화면 | ⚠ | ⚠ 로그인 화면 + 앱 자체 '에뮬레이터에서는 실행할 수 없습니다' | 실기기 확인 필요 |
| 쿠팡이츠 (com.coupang.mobile.eats) | ✅ 시작 화면 | ✅ | ✅ | |
| 요기요 (com.fineapp.yogiyo) | ⚠ 30초에 검은 화면 | ✅ 권한 안내 | ✅ | 첫 실행만 느림(오류 없음) |
| 카카오페이지 (com.kakaopage.app?) | — | — | — | 스토어에 설치 버튼 없음 (패키지 이름 확인 필요), 시험 못 함 |

### ❌ 네이버 카페 — 첫 화면(Activity) 이 안 만들어짐 (엔진 의심, 조사 필요)
- 공간 프로세스는 살아 있고 맨 위는 `ProxyActivity$P0` 인데 화면은 검음. 로그에 카페 Activity 의 `callActivityOnCreate` 가 한 번도 없음
- Application 초기화는 끝까지 감(WorkManager, NTracker InitProvider, `FirebaseCrashlytics: Initializing … for com.nhn.android.navercafe` 가 마지막). 그 뒤 강제 종료까지 아무 로그 없음 → 시작 Activity 전달이 사라졌거나 메인 스레드가 멈춤. 오류·ANR 없음
- 눈에 띄는 것: `E [NeloIn]: BaseBuilder, Logger build failed, please call enableMultiProcess(context) if in a ContentProvider or not in main process` (네이버 Nelo 가 자기를 주 프로세스가 아니라고 봄 → 프로세스 이름 후킹 확인), `GmsProxy: Failed to get gms service binder`
- 다음: 메인 스레드 스택 덤프(`kill -3`)로 멈춤인지 Activity 전달 유실인지 가르기

### ⚠ 네이버 블로그 — ③ 에서 스스로 종료
- ①② 정상(네이버 로그인 화면). ③ 다시 열기에서 `LoginWrapperActivity` → `NidLoginActivity` 시작 직후 `System.exit called, status: 0` (오류 스택 없음)
- 바로 앞 `FirebaseSessions: Process com.nhn.android.blog is stale`, `FA: SecurityException: Unknown calling package name 'com.nhn.android.blog'`
- 앱이 일부러 끄는 것으로 보임(보안 검사인지, 로그인 상태 꼬임 처리인지 모름). 한 번 더 열면 되는지 다시 확인 필요. 우회하지 않음

### ❌ 무신사 — 앱 보안 모듈이 스스로 종료 (blocked)
- `libAppSuit.so` (스틸리언 AppSuit 앱 보호) 를 읽고 약 6초 뒤 `Fatal signal 7 (SIGBUS), code 1 (BUS_ADRALN), fault addr 0x41022` — 세 단계 모두 같은 주소(`#00 pc 0000000000041022 <unknown>`). 보호 모듈이 일부러 내는 종료로 보임
- 엔진으로 고칠 대상 아님 (보안 검사 우회 안 함) → '안 열려요' 목록 후보

### 에브리타임 — 화면은 되지만 Firebase 초기화 경합 (엔진 의심, 낮은 순위)
- `NoClassDefFoundError: com.google.firebase.perf.config.RemoteConfigManager` (뒤쪽 스레드 여러 번), 원인 `ExceptionInInitializerError` ← `IllegalStateException: Default FirebaseApp is not initialized in this process com.everytime.v2`
- 같은 프로세스에서 10ms 앞에 `FirebaseApp: Device unlocked: initializing all Firebase APIs for app [DEFAULT]` 가 찍힘 → Firebase Perf 가 FirebaseApp 준비 전에 읽음. 원본에서는 FirebaseInitProvider 가 Application 보다 먼저 돌아서 안 나는 순서 문제로 보임 (무신사도 `WorkManager is not initialized properly` 같은 경고)
- 프로세스는 살아 있고 화면 정상

### Compat.kt 제안 (아직 안 고침)
- ok 추가: 밴드, 네이버 지도, 네이버 웹툰, 카카오T, 에브리타임, 오늘의집, 11번가, G마켓, 쿠팡이츠, 요기요
- blocked 추가: 무신사 (`com.musinsa.store`, 앱 보안 모듈)
- 보류: 네이버 카페(엔진 조사), 네이버 블로그(③ 다시 확인), 지그재그(실기기 확인)

## 2026-12-11 삼성 인터넷 빈 화면 — 사용자 실기기 로그 (SM-S948N, Android 17, 1.4.4)
- 증상: 공간에서 삼성 인터넷을 열면 아무 화면도 안 나옴. 로그: `IllegalArgumentException: Can't use instance name '0' with non-isolated non-sdk sandbox service 'ProxyService$P1'` (bindServiceInstance)
- 원인: Chromium 은 웹 페이지를 그리는 렌더러를 격리 서비스 + 인스턴스 이름('0','1'…)으로 띄운다. 엔진이 이것을 격리가 아닌 스텁 서비스로 옮기면서 이름을 남겨 AMS 가 거절 → 렌더러가 안 떠 빈 화면.
  옛 bindIsolatedService 훅은 이름을 지웠지만 Android 14+ 의 bindServiceInstance 훅은 안 지웠다.
- 고침: 스텁 서비스로 옮길 때 bindServiceInstance 의 instanceName 을 null 로 (`IActivityManagerProxy.BindServiceCommon`).
- 확인 emulator-5556 (Android 17, Play 스토어에서 삼성 인터넷 설치): 공간에서 첫 화면 → 시작 안내 → 홈 → en.m.wikipedia.org 페이지 정상 표시, 렌더러 프로세스 2개가 각각 따로 뜸, 'instance name' 오류 0건. 시험 뒤 공간·원본 앱 지움
- Chrome(com.android.chrome) 은 이것과 별개: 렌더러를 띄우기 전, 시작 2초 만에 네이티브 SIGTRAP(TrichromeLibrary). 계속 '안 열려요'

## 2026-12-11 초대 링크가 Play 스토어를 거쳐 공간 앱으로 안 감 (사용자 실기기: 삼성 인터넷 → 피클 초대 코드)
- 원인: 공간 앱이 Play 스토어 앱 페이지(market://details?id=X, https://play.google.com/store/apps/details?id=X)를 열면 엔진이 공간 밖 진짜 Play 로 보냈다.
  Play 에서 '열기'를 눌러도 공간 밖 원본 앱이 열리고, 실기기에서는 Play 가 제대로 안 열려 거기서 멈춤.
- 고침: 그 앱 X 가 같은 공간에 있으면 Play 를 거치지 않고 공간의 X 첫 화면을 연다 (`ActivityManagerCommonProxy.openInstalledFromStoreLink`, Play '열기'와 같은 동작). 공간에 없으면 예전처럼 Play.
- 시험 `tools/compat/linktest/` (index.html 을 `python3 -m http.server 8765` + `adb reverse tcp:8765 tcp:8765` 로 띄우고 공간 브라우저에서 http://localhost:8765/, `tap.sh <y> <이름>`)
  emulator-5556, 공간에 삼성 인터넷 + 피클(com.pickle.client): 1 market:// → 공간 피클 ✅, 2 play.google.com → 공간 피클 ✅, 3 intent://(scheme+package) → 공간 피클 ✅ (고치기 전에도 됨). 고치기 전 1 은 공간 밖 Play 의 피클 페이지('열기')로 갔음
- 초대 코드가 앱에 전달되는지는 피클의 방식(서버 매칭·클립보드 등)에 달림 → 실기기 확인 필요

## 2026-12-12 바로가기로 다시 열면 0.1초 켜졌다 꺼지고, 한 번 더 눌러야 열림 (사용자 실기기, 피클 공간 2개, 1.4.5 개인용)
- 원인: 공간 앱을 띄우는 시작 화면(LauncherActivity, 앱 아이콘·이름)이 공간 앱을 띄운 뒤에도 끝나지 않고 자기 태스크(여러개 affinity)에 남았다.
  다음 실행은 그 태스크로 '맨 위에 전달'(START result code=3)되어 남은 화면이 onResume 에서 바로 finish → 깜빡이고 꺼짐.
  그다음 실행은 태스크가 없어 정상 → **실패·성공이 번갈아** 나옴. 바로가기·위젯·앱 안 '열기' 모두 같은 길이라 공통 문제
- 고침: 공간 앱에 가려지면(onStop) 시작 화면을 끝내고, 남아 있을 때 새 요청이 오면(onNewIntent) 그 요청으로 다시 띄운다
- 확인 emulator-5556: 고치기 전 실행 → 홈 → 실행 6번 중 2·4·6번째가 홈 화면에 머묾(로그 result code=3). 고친 뒤 8번 모두 공간 앱이 맨 위
  (같은 공간 4번 + 두 공간 번갈아 4번), 'result code=3' 0건

## 2026-12-12 두 번째 피클 공간이 안 열림, 강제 종료 뒤에도 안 됨 (사용자 실기기, 71495cf 개인용)
- 로그: `Using WebView from more than one process at once with the same data directory` — 공간 user 0 의 새 피클 프로세스가 열 때마다 꺼짐,
  잠금 주인은 몇 시간째 살아 있던 옛 피클 프로세스(pid 11186). 그 사이 엔진 서버(:black)가 다시 떴다(pid 24711 → 14502)
- 원인: 서버가 죽었다 다시 뜨면 새 서버는 살아 있는 공간 앱 프로세스를 모른다 → 같은 공간을 열면 프로세스를 하나 더 만들고(같은 데이터 폴더),
  옛 프로세스는 엔진의 강제 종료 목록에도 없어 안 꺼지는 고아로 남는다. 바로가기 깜빡임(e7163dc)과는 다른 문제
- 재현 emulator-5556: 피클 공간 2개 실행 → `run-as kr.yeoreogae.app kill <:black pid>` → 다시 열기 반복하니 피클 프로세스가 5개까지 쌓임
- 고침: 공간 앱 프로세스가 서버 바인더 죽음을 감시하다가 서버가 죽으면 스스로 끝낸다 (`BActivityThread.watchServerDeath`)
- 확인: 같은 순서로 서버를 죽이면 두 피클 프로세스가 바로 끝나고('engine server died' 로그), 다시 열면 공간마다 프로세스 1개, 화면 정상

## 2026-12-13 초대 링크로 피클을 열면 피클이 바로 꺼지고 브라우저로 돌아감 (사용자 실기기 1.4.6-1, 다시 하면 됨)
- 로그: 피클 공간 프로세스가 열린 지 3초 만에 `SecurityException: Binding only allowed within app` (FirebaseMessaging 의 within-app 서비스 바인더, `Binder.getCallingUid() != Process.myUid()` 이면 던짐)
- 원인: 공간 프로세스를 띄울 때 엔진이 `callingBUid` 에 **그 프로세스를 띄운 다른 공간 앱**(여기선 공간의 삼성 인터넷)의 appId 를 넣었다.
  getCallingUid 후킹은 이 값을 돌려주므로 피클의 getCallingUid=10005(브라우저), myUid=10006(피클) → Firebase 가 앱을 죽임.
  Firebase 가 자기 서비스에 붙는 때(토큰 갱신 등)에만 일어나 '가끔' 꺼지고 다시 하면 됨. 홈 화면·바로가기로 열 때는 띄운 쪽이 공간 밖이라 자기 appId 라 문제없었음. PendingIntent 만든 앱도 브라우저로 기록되고 있었음
- 고침: `BProcessManagerService.startProcessLocked` 에서 callingBUid 를 항상 자기 appId 로 (안 쓰게 된 getBUidByPidOrPackageName 삭제)
- 확인 emulator-5556 (`tools/compat/linktest/uid_test.sh 1`, 공간 user 1 에 삼성 인터넷 + 피클, 링크 1 market://): 고치기 전 mapping 10054 ≠ PlayCore UID 10055 (실기기와 같은 어긋남) → 고친 뒤 10055 = 10055, 30초 동안 꺼지지 않음. 홈에서 여는 보통 실행도 10055 = 10055. 시험 뒤 공간·원본 앱 지움

## 2026-12-17 SM-S948N (Android 17), 시험판 1.4.8-2
- 콜드 스타트 10번: 0.12~0.18초, 응답 없음·비정상 종료 0, 엔진 연결 ~25ms (C12 확인)
- 오류 기록 '휴대폰에 저장' 동작. 남은 공간 종료 기록 10개 = 12-15 18:18 피클 공간 0·1·5번 IOCore NPE (d86913f 로 고침)
- Push registrations: 피클 0·1·5 → 779715102257, 삼성 브라우저 0·1·5 → 280280393695. 카카오톡 공간은 없음 (552367303137 항목은 확인 불가)
- 피클 공간 열기: 프로세스 p0·p1·p2, 중복 프로세스·WebView 오류·종료 없음. 홈 배지로 공간 알림 도착 확인
- F4 실행 중: 머리글 '실행 중 3개 · 모두 종료', 줄마다 '● 실행 중' (프로세스 수와 같음)
- F5 최근 앱: 공간 작업 2개 모두 iconBitmap=true (배지 그림 들어감). 모양은 대화 미리보기 때문에 캡처 안 함 → 사용자 눈으로
- F3 알림 잘 받기: 알림 허용 ✓, 배터리 '제한 없음' 아님(!) — dumpsys deviceidle 와 같음, 백그라운드 허용 ✓, 삼성 잠자는 앱 안내. '설정 열기' → 앱 정보 화면
- 링크 고르기: VIEW https → 삼성 브라우저 공간 3개만, 뒤로 가면 닫힘
- 글꼴 200%: 홈·공간 메뉴·설정 잘림 없음 (최근 공간 카드 '삼성 브라...' 줄임표, 짧은 값 '꺼짐'은 옆에 둠). 끝나고 1.0 으로
- 사용자 손이 필요해 남은 것: 푸시 메시지 시험, 여러개 잠금 지문, 위젯·타일 놓기, 사진 공유 보내기, 백업(Drive), 최근 앱 배지 눈으로
- 주의: 공간 앱 화면도 맨 앞 패키지가 kr.yeoreogae.app → tools/phone/p.sh 는 클래스(kr.yeoreogae.*)까지 보고 그때만 읽고 누름

## 2026-12-18 SM-S948N, 1.4.8-2 → 1.4.8-3 (store/IMPROVEMENTS.md I)
- Play 자동 업데이트(피클) 뒤 종료 0, Play 판 1.4.8 (22) 설치 확인
- 1.4.8-3 설치 뒤 시작 0.13초, 고아 채널 18개 정리, 저장공간 화면 맨 위부터

## 2026-12-19 피클 공간 로그인 풀림 → 다시 로그인 안 됨 (사용자 폰 SM-S948N Android 17, 개인판 1.4.8-3, 로그 tools/phone/logs/2026-12-20/, git 제외)
- 화면: 전화번호 입력 → '이 기기에서는 로그인할 수 없어요 / 이 기기는 로그인에 필요한 보안 확인을 지원하지 않아요'
- 로그(공간 프로세스 :p1, 10:21:53~54): `PlayCore IntegrityService: Phonesky is not installed`(공간 안에서는 Play 스토어가 안 보임) → `AndroidAppKeyVendor: play_integrity_error code=-7`(APP_UID_MISMATCH: 요청한 uid 가 여러개라 피클 이름과 안 맞음) → 바로 위 대화상자
- 판단: 피클이 로그인 때 Google Play 무결성 확인(기기·앱 진위 확인)을 요구. 복제 환경에서는 구조적으로 통과할 수 없고, 통과시키려면 다른 앱 신원을 Google 에 속여야 하므로 하지 않는다 (Compat.blocked 의 '우회하지 않는다' 방침과 같음)
- 로그인이 풀린 원인은 로그 범위(10:21:47~) 밖이라 확정 못 함. 피클이 12-18 01:08 Play 업데이트된 뒤 세션 재확인에 무결성 확인을 쓰기 시작했을 가능성
- 대응 (6f1f852, 시험판 1.5.0-1): 엔진이 무결성 확인 시도(무결성 서비스 연결, 또는 무결성 라이브러리의 Play 스토어 조회)를 공간별로 표시만 하고, 공간 메뉴 맨 위에 '이 앱은 Google Play 보안 확인을 써요 — 공간에서는 새로 로그인이 막히거나 다시 확인할 때 로그아웃될 수 있어요' 안내 (14개 언어). 에뮬레이터: 토스 표시·안내 확인, 데모 앱 3개는 표시 안 됨. 피클은 폰에서 1.5.0-1 로 메뉴 안내 확인 필요
