# 공간 엔진 출처

`engine/` 폴더의 모듈(Bcore, black-reflection, compiler)은 아래 오픈소스 프로젝트에서 가져와 수정한 것입니다.
라이선스: Apache License 2.0 (`engine/LICENSE`)

- BlackBox — Copyright niunaijun (https://github.com/FBlackBox/BlackBox)
- NewBlackbox — ALEX5402 (https://github.com/ALEX5402/NewBlackbox)
- BlackBox Reborn — fdavids77 (https://github.com/fdavids77/BlackBoxReborn)
  - 기준 커밋: 7b86a9d62a974650e0659825758931cd91140827 (2026-08-14)

'여러개'에서 바꾼 점은 각 파일의 `[여러개 수정]`/`[여러개 추가]` 주석과 git 기록에 남깁니다. 주요 내용:
- 외부 로그 업로드, 공용 다운로드 폴더 로그 기록, Play Integrity 토큰 중계 제거
- 기기 정보 위장(VirtualSpoof)·탐지 우회(AntiDetection, AntiVirtualDetectProxy) 제거
- 일괄 권한 선언 제거, 대리 구성요소 exported=false
- Android 14+ 호환: PackageParser 우선, LocaleManager 가상화, checkPermissionForDevice uid 변환
- 공간별 알림 이름·끄기, 메인 스레드가 죽을 때만 공간 앱 종료
