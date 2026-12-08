#!/bin/zsh
# usage: check.sh "Name One" "Name Two" ...  → Play(미국) 검색 상위 8개 제목 중 이름(공백 무시)이 들어간 것
for n in "$@"; do
  q=$(echo "$n" | sed 's/ /+/g')
  titles=$(curl -s -A 'Mozilla/5.0' "https://play.google.com/store/search?q=$q&c=apps&hl=en&gl=US" | grep -o '<span class="DdYX5">[^<]*</span>' | sed 's/<[^>]*>//g;s/&amp;/\&/g' | head -8)
  key=$(echo "$n" | tr -d ' ' | tr '[:upper:]' '[:lower:]')
  hits=$(echo "$titles" | while read t; do k=$(echo "$t" | tr -d ' ' | tr '[:upper:]' '[:lower:]'); [[ "$k" == *"$key"* ]] && echo -n "$t | "; done)
  echo "$n => ${hits:-(없음)}"
done
