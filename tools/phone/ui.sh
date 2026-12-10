#!/bin/zsh
# 에뮬레이터 화면의 글자/설명 → 좌표 (첫 번째). 사용: tools/phone/ui.sh "글자" [순번]  → "x y"
adb exec-out uiautomator dump /dev/tty 2>/dev/null | python3 -I -c "
import sys,re
x=sys.stdin.read(); want=sys.argv[1]; idx=int(sys.argv[2]) if len(sys.argv)>2 else 0
hits=[]
for m in re.finditer(r'(?:text|content-desc)=\"([^\"]+)\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',x):
    if m.group(1)==want: a,b,c,d=map(int,m.groups()[1:]); hits.append(((a+c)//2,(b+d)//2))
print(*hits[idx]) if len(hits)>idx else sys.exit(1)" "$@"
