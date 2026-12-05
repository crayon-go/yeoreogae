#!/bin/zsh
# usage: tap-text.sh <device> "<보이는 글자>" [n번째(기본 1)]
D=$1; T=$2; N=${3:-1}
adb -s $D shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
B=$(adb -s $D shell cat /sdcard/ui.xml | python3 -c '
import sys,re
xml=sys.stdin.read(); t=sys.argv[1]; n=int(sys.argv[2])
hits=[m for m in re.finditer(r"<node [^>]*>", xml) if re.search(r"(text|content-desc)=\"%s\"" % re.escape(t), m.group(0))]
if len(hits)<n: sys.exit(1)
b=re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", hits[n-1].group(0)).groups()
x1,y1,x2,y2=map(int,b); print((x1+x2)//2,(y1+y2)//2)' "$T" "$N") || { echo "not found: $T"; exit 1; }
adb -s $D shell input tap ${=B}
echo "tapped $T at $B"
