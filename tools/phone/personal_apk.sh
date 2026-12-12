#!/bin/zsh
# 폰 시험용 개인판 APK 만들기: 버전마다 1, 2, 3… 번호를 붙인다 (예: 1.4.5-4).
# usage: tools/phone/personal_apk.sh "이번에 들어간 수정 한 줄"
#  - 번호: tools/phone/TEST_BUILDS.md 에서 같은 버전의 마지막 번호 + 1 (버전이 바뀌면 1부터)
#  - 앱 안 버전 줄·오류 기록 첫 줄에 '1.4.5-N' 으로 보임
#  - dist/ 에는 최신 개인판 하나만 둔다 (예전 개인판 APK 는 지움)
#  - 커밋하지 않은 변경이 있으면 멈춘다 (번호 ↔ 커밋이 정확히 맞게)
set -e
cd ${0:A:h}/../..
NOTE=${1:?"수정 내용 한 줄을 넣어 주세요"}
[[ -z $(git status --porcelain -- app engine) ]] || { echo "app/engine 에 커밋 안 한 변경이 있음"; exit 1; }
VER=$(grep -m1 'versionName = ' app/build.gradle.kts | sed -E 's/.*"(.*)".*/\1/')
LOG=tools/phone/TEST_BUILDS.md
LAST=$(grep -E "^\| $VER-[0-9]+ " $LOG 2>/dev/null | tail -1 | sed -E "s/^\| $VER-([0-9]+) .*/\1/")
N=$(( ${LAST:-0} + 1 ))
HASH=$(git rev-parse --short HEAD)
./gradlew -q :app:assemblePersonalRelease -PtestBuild=$N
OUT=dist/yeoreogae-personal-$VER-$N.apk
rm -f dist/yeoreogae-personal-*.apk
cp app/build/outputs/apk/personal/release/yeoreogae-personal-release.apk $OUT
echo "| $VER-$N | $(date '+%Y-%m-%d %H:%M') | $HASH | $NOTE |" >> $LOG
echo "$OUT ($HASH)"
