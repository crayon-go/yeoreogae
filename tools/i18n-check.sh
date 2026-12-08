#!/bin/zsh
# 영어(values)·한국어(values-ko) 문자열 키가 짝이 맞는지, 코드에 한글 문구가 남았는지 확인한다.
cd ${0:A:h}/../app/src/main
keys() { cat res/$1/strings*.xml 2>/dev/null | grep -oE '<(string|plurals|string-array) name="[^"]+"' | sed 's/.*name="//;s/"//' | sort; }
diff <(keys values) <(keys values-ko) > /dev/null && echo "keys: ok ($(keys values | wc -l | tr -d ' '))" || { echo "keys differ (< en only, > ko only):"; diff <(keys values) <(keys values-ko) | grep '^[<>]'; }
echo "Korean literals left in Kotlin (comments excluded):"
grep -rnE '"[^"]*[가-힣][^"]*"' --include='*.kt' java | grep -vE '^\S+:\s*(//|\*|/\*)' | grep -v 'Docs.kt' || echo "  none"
