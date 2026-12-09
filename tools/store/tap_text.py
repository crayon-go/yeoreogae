"""화면에서 글자(또는 설명)가 같은 요소를 눌러 준다: python3 -I tools/store/tap_text.py <serial> "<글자>" [n번째=0] [--scroll]
찾지 못하면 --scroll 일 때 아래로 밀며 다시 찾는다. 못 찾으면 종료 코드 1."""
import re
import subprocess
import sys
import time


def dump(serial):
    subprocess.run(["adb", "-s", serial, "shell", "uiautomator", "dump", "/sdcard/ui.xml"], capture_output=True)
    return subprocess.run(["adb", "-s", serial, "shell", "cat", "/sdcard/ui.xml"], capture_output=True, text=True).stdout


def find(xml, label):
    import html
    out = []
    for m in re.finditer(r'<node [^>]*?>', xml):
        n = m.group(0)
        t = re.search(r' text="([^"]*)"', n)
        d = re.search(r' content-desc="([^"]*)"', n)
        b = re.search(r' bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
        vals = {html.unescape(t.group(1)) if t else "", html.unescape(d.group(1)) if d else ""}
        if label in vals and b:
            x1, y1, x2, y2 = map(int, b.groups())
            out.append(((x1 + x2) // 2, (y1 + y2) // 2))
    return out


def main():
    serial, label = sys.argv[1], sys.argv[2]
    idx = int(sys.argv[3]) if len(sys.argv) > 3 and sys.argv[3].isdigit() else 0
    scroll = "--scroll" in sys.argv
    for _ in range(8 if scroll else 1):
        hits = find(dump(serial), label)
        if len(hits) > idx:
            x, y = hits[idx]
            subprocess.run(["adb", "-s", serial, "shell", "input", "tap", str(x), str(y)])
            print(f"tap {label} @ {x},{y}")
            return
        if scroll:
            subprocess.run(["adb", "-s", serial, "shell", "input", "swipe", "540", "1800", "540", "900", "400"])
            time.sleep(1)
    print(f"not found: {label}", file=sys.stderr)
    sys.exit(1)


main()
