# 프로덕션(정식 출시) 준비 — Multi Apps / 여러개

작성 2026-12-11. 콘솔 앱 ID 4973842081525926916 (`store/PLAY_CONSOLE.md` 맨 위 참고, 다른 앱과 헷갈리지 말 것).

## 0. 언제 신청할 수 있나

대시보드 **"프로덕션 액세스 신청"** 카드의 세 줄이 모두 체크되면 **프로덕션 신청** 버튼이 풀린다.

| 요건 | 상태 |
|---|---|
| 비공개 테스트 버전 게시 | ✅ 1.3.3 (2026-12-06) ~ 1.4.7 (2026-12-13) |
| 12명 이상의 테스터가 참여 선택 | ✅ (2026-12-08 확인) |
| 12명 이상을 대상으로 14일 이상 테스트 | ⏳ 12명이 된 날부터 14일 → **2026-12-21 쯤** (12-13 카드: '현재 6일 동안 참여를 선택한 테스터 12명') |

- 14일은 **12명 이상이 참여 중인 날만** 센다. 한 명이라도 나가서 11명이 되면 시계가 멈춘다 → 그때까지 테스터에게 앱을 지우지 말아 달라고 부탁.
- 신청 뒤 Google 검토는 보통 **7일 안**. 승인 메일이 오면 아래 2단계.

## 1. 신청 설문 답안 (복사해서 붙여 넣기)

질문은 [Play 고객센터 안내](https://support.google.com/googleplay/android-developer/answer/14151465#production) 기준. 콘솔이 한국어라 한국어로 쓰되, 검토자를 위해 영어도 붙인다(둘 중 하나만 넣어도 됨, 영어 권장).
**⚠ 사용자 확인 필요**: 1-1·1-2 (테스터를 실제로 어떻게 모았는지), 숫자는 신청 당일 대시보드 값으로 바꾼다.

### 1부. 비공개 테스트

**1-1. 테스터를 어떻게 모집했나요?** → (사용자 확인) 보통 '친구·가족', '동료' 선택. Google 그룹스(`ohmyyeoreogae@googlegroups.com`)로 초대했다.

**1-2. 테스터를 모집하기가 얼마나 쉬웠나요?** → (사용자 확인)

**1-3. 비공개 테스트 동안 테스터의 참여도를 설명해 주세요.**

```text
테스터들은 업무용·개인용 계정을 나눠 쓰는 실제 사용 방식대로, 자기 폰의 메신저·SNS·쇼핑 앱을 공간에 넣어 매일 사용했습니다. 테스트 기간 동안 9개 버전(1.3.3 → 1.4.7)을 배포했고 테스터들은 각 버전을 받아 사용했습니다. 앱 안의 '오류 기록 보내기'로 로그 파일을 보내 주었고, 공간 만들기·공간 앱 실행·알림·링크 열기·공간 잠금·광고 표시 흐름을 주로 사용했습니다.
```

```text
Testers used the app daily the way it is meant to be used: they put their own messenger, social and shopping apps into separate spaces to keep work and personal accounts apart. We shipped 9 versions during the test (1.3.3 → 1.4.7) and testers updated and kept using each version. They sent log files through the in-app "Send error log" feature. The most used flows were creating spaces, running apps in a space, notifications, opening links in a space, space lock and the ad flow.
```

**1-4. 테스터에게 받은 의견 요약과 수집 방법**

```text
수집 방법: 앱 설정의 '오류 기록 보내기'(테스터가 직접 로그 파일을 공유), 메신저·이메일로 받은 직접 의견, Play Console Android vitals.
주요 의견: (1) 공간 안 카카오톡에서 카카오 계정 로그인이 안 됨, (2) 공간 메신저 앱의 푸시 알림이 오지 않음, (3) 일부 앱(카카오톡·X·쿠팡·Messenger·피클)이 공간에서 꺼지거나 멈춤, (4) 화면을 끄면 공간 앱의 음악·업로드가 멈춤, (5) 영어 등 다른 언어 지원 요청, (6) 같은 회사 앱끼리 로그인을 함께 쓰고 싶다는 요청, (7) 공간의 브라우저가 빈 화면이고 초대 링크가 같은 공간의 앱으로 가지 않음, (8) 바로가기로 열 때 깜빡이고 꺼짐. 모두 테스트 기간 안에 고쳐 배포했습니다.
```

```text
How we collected it: the in-app "Send error log" feature (testers share a log file themselves), direct messages and e-mail, and Android vitals in Play Console.
Main feedback: (1) Kakao account sign-in did not work inside a space, (2) push notifications of messenger apps in a space did not arrive, (3) some apps (KakaoTalk, X, Coupang, Messenger, Pickle) closed or froze in a space, (4) music and uploads in a space stopped when the screen was turned off, (5) requests for English and other languages, (6) requests to share one sign-in between apps from the same company, (7) a blank browser in a space and invite links not reaching the app in the same space, (8) a space flickering and closing when opened from a shortcut. All of these were fixed and shipped during the test.
```

### 2부. 앱

**2-1. 대상 사용자** 

```text
업무용·개인용처럼 한 앱에 계정을 두 개 이상 쓰는 성인 스마트폰 사용자 (메신저·SNS·쇼핑 앱을 계정별로 나눠 쓰려는 사람). 영어·한국어 포함 14개 언어 지원.
```

```text
Adult smartphone users who use two or more accounts in the same app, e.g. work and personal (messenger, social and shopping apps). Available in 14 languages including English and Korean.
```

**2-2. 앱이 사용자에게 어떤 가치를 주나요?**

```text
폰에 설치된 앱을 독립된 '공간'에서 하나 더 실행해, 로그아웃·재로그인 없이 계정을 바로 바꿔 쓸 수 있습니다. 공간마다 로그인과 데이터가 따로 저장되고, 공간 이름·색으로 구분하며, 알림에 공간 이름이 표시되고 눌러서 그 공간으로 바로 갑니다. 공간 잠금(지문), 링크를 원하는 공간에서 열기, 홈 화면 바로가기·위젯을 제공합니다. 회원가입이 없고 운영자 서버로 개인정보를 보내지 않으며, 모든 기능이 무료(광고 지원)입니다.
```

```text
It runs a second copy of an installed app in an isolated "space", so users can switch accounts instantly without logging out and back in. Each space keeps its own sign-in and data, has its own name and color, and notifications show the space name and open that space directly. It also offers space lock (fingerprint), opening links in a chosen space, home screen shortcuts and a widget. There is no sign-up, no personal data is sent to our servers, and every feature is free (ad-supported).
```

**2-3. 첫 1년 예상 설치 수** → 추천: **10,000 미만** (처음 정식 출시, 마케팅 계획 없음. 크게 잡을 필요 없음)

### 3부. 출시 준비

**3-1. 비공개 테스트에서 배운 것으로 무엇을 바꿨나요?**

```text
1.3.3 → 1.4.7 동안: 공간 안 카카오 계정 로그인(웹 로그인 창을 앱 안에서 열고 공간으로 돌아오게), 공간 앱 푸시 알림 전달, 카카오톡·X·쿠팡·Messenger·피클이 꺼지거나 두 번 실행되던 문제와 같은 오류가 되풀이되며 멈추던 문제 수정, 화면을 꺼도 음악·업로드가 계속되도록 포그라운드 서비스 지원, 14개 언어 UI, 공간 잠금, 한 공간에 앱 여러 개(로그인 공유), 사진·파일 공유 받기, 공간 설정 백업, 위젯·빠른 설정 타일, 큰 글꼴·화면 낭독기 접근성 개선, 첫 실행 속도 개선, 공간 브라우저 빈 화면·초대 링크를 같은 공간 앱으로 열기·바로가기 깜빡임 수정. 유료 이용권 대신 광고로 바꾸고, 광고 빈도를 줄였습니다(설치 첫날·새 알림이 온 공간은 광고 없음).
```

```text
From 1.3.3 to 1.4.7 we: made Kakao account sign-in work inside a space, delivered push notifications to apps in a space, fixed KakaoTalk, X, Coupang, Messenger and Pickle closing or running twice and a freeze caused by a repeating error, kept music and uploads running with the screen off (foreground services), added a UI in 14 languages, space lock, several apps sharing one space (shared sign-in), receiving shared photos and files, backup of space settings, a widget and quick settings tile, accessibility fixes for large fonts and screen readers, faster first launch, and fixed a blank browser in a space, opening invite links in the same space and a shortcut flicker. We replaced the paid pass with ads and reduced ad frequency (no ads in the first 12 hours or for a space with a new notification).
```

**3-2. 출시할 준비가 됐다고 어떻게 판단했나요?**

```text
테스터가 보고한 문제를 모두 고쳐 배포했고, 최근 버전에서 Android vitals 의 비정상 종료·ANR 이 없습니다(28일 동안 이전 버전 1.4.0 에서 ANR 1건, 원인을 고침 — 2026-12-13 확인). 인기 앱 30여 개의 공간 실행을 직접 시험해 결과를 기록했고, 보안 검사로 공간을 막는 앱(은행 등)은 앱 설명에 미리 알렸습니다. 데이터 보안·광고·권한 선언을 모두 마쳤습니다.
```

```text
All issues reported by testers are fixed and shipped, and Android vitals shows no crashes or ANRs on recent versions (one ANR on an older version in 28 days, cause fixed). We tested 30+ popular apps in a space and recorded the results, and the listing tells users up front that apps with their own security checks (banking etc.) cannot run in a space. Data safety, ads and permission declarations are complete.
```

> 신청 당일 숫자 확인: 대시보드 기기 획득 수(2026-12-11: 19)·처음 실행 14, vitals 크래시·ANR, `tools/compat/RESULTS.md` 의 시험 앱 수. 다르면 문장을 고친다.

## 2. 승인 뒤 출시 절차

1. **국가**: 프로덕션 → 국가/지역 → **모든 국가 추가** (2026-12-08 결정).
   - 비판매자 계정이라 EU 디지털 서비스법(DSA) 판매자 정보가 없음 → EU 에서 문제가 생기면 그때 EU 를 빼거나 사업자등록 후 판매자로 바꾼다.
2. **버전**: 프로덕션 → 새 버전 만들기 → **'라이브러리에서 추가'로 Alpha 의 최신 AAB(지금 21 = 1.4.7)** 를 고른다 (새로 빌드하지 않음). 출시 노트는 '이전 버전에서 복사'(17개 언어).
3. **단계적 출시**: 처음 **20%** → 이틀 동안 vitals(크래시·ANR)·리뷰 이상 없으면 **50%** → **100%**.
   - 사용자 인식 크래시율 1.09%·ANR 0.47% 를 넘으면 Play 노출이 줄어든다. 넘으면 출시 중지 후 수정판.
4. 게시 개요에서 검토 전송. API 우회 SDK 경고는 지금까지처럼 '앱을 대대적으로 변경해야 함'으로 무시. '한국 개발자 추가 정보'(사업자번호 등)가 다시 요구되면 멈추고 사용자에게 알림 (`PLAY_CONSOLE.md` '한국 개발자 추가 정보').
5. 관리형 게시는 꺼져 있음 → 승인되면 바로 게시.

## 3. 출시 직후 (당일)

1. **AdMob 스토어 연결** (광고 '제한 게재' 풀기): AdMob → 앱 → 여러개 `~4800432230` → '스토어 추가' → Google Play → `com.mintchoco.yeoreogae` 검색 → 선택 → 계속.
   - 검색에 안 나오면 Play 공개 후 몇 시간~하루 기다렸다 다시.
   - 연결 뒤 '검토 필요' → 보통 며칠 안에 **준비됨**. app-ads.txt 는 `crayon-go.github.io/app-ads.txt` (도메인 루트) 그대로.
2. 스토어 페이지 확인: 한국어·영어 페이지에 새 아이콘·스크린샷·태블릿 스크린샷, 설명의 '지원하지 않는 앱' 문구.
3. 테스터 그룹에 "정식 출시됐어요, 리뷰 부탁" 안내 (앱 안 리뷰 요청 `review/ReviewAsk.kt` 도 있음).

## 4. 출시 뒤 매일 볼 것 (첫 2주)

| 무엇 | 어디서 | 기준 |
|---|---|---|
| 사용자 인식 크래시율·ANR율 | Play Console → Android vitals | 1.09% · 0.47% 아래 |
| 새 크래시 묶음 | vitals → 비정상 종료 및 ANR | 새로 생기면 스택 보고 수정 |
| 리뷰 | Play Console → 평점 및 리뷰 | 하루 안에 답글 (어떤 앱이 안 되는지 물어 `RESULTS.md` 에 추가) |
| 광고 일치율·eCPM | AdMob → 앱 개요 | 일치율 급락 = 정책 문제 확인 |
| 정책 알림 | Play Console 받은편지함·정책 상태 | 즉시 대응 |

## 5. 앱 콘텐츠 신고 상태 (이미 끝남, 바꿀 것 없음)

개인정보처리방침(한·영) · 광고 포함 · 광고 ID · 앱 액세스(제한 없음) · 콘텐츠 등급 · 타겟층(만 18세 이상) · 데이터 보안(AdMob 분) · 위치 권한 선언 · 포그라운드 서비스 선언 · 정부 앱/금융/건강 해당 없음. 근거는 `store/PLAY_CONSOLE.md`, `store/listing.md`.
