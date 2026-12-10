"""E1 아이콘 C(앱 격자 + 더하기)를 앱 리소스·스토어 아이콘으로 만든다.

    python3 -I tools/icon/apply_c.py

만드는 것 (app/src/main/res/drawable):
  ic_launcher_background.xml  보라 그라데이션 (적응형 아이콘 배경)
  ic_logo_foreground.xml      흰 타일 3 + 민트 '+' 타일 (적응형 아이콘 앞그림, 108 기준 안전 영역 안)
  ic_logo_monochrome.xml      테마 아이콘(단색): 타일 3 + '+' (모양만, 알파로 그림)
  ic_logo.xml                 앱 안 로고 (배경까지 그린 둥근 사각, 72 기준)
  ic_tile.xml                 빠른 설정 타일 (24, 흰색 한 가지)
그리고 store/app_icon_512.png (Play 가 모서리를 깎으므로 꽉 찬 정사각형).
"""
import os
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, "app", "src", "main", "res", "drawable")
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

G1, G2 = "#FF8366FF", "#FF5333E0"   # 그라데이션 (왼쪽 위 → 오른쪽 아래)
MINT = "#FF34D1A8"
WHITE = "#FFFFFFFF"

# 108 기준 타일 (x, y), 크기 20, 모서리 6, 간격 6 → 31..77 (안전 영역 지름 66 안)
TILES = [(31, 31), (57, 31), (31, 57)]
PLUS_TILE = (57, 57)
S, R = 20, 6


def tile_path(x, y, s=S, r=R, k=1.0, dx=0.0):
    x, y, s, r = x * k + dx, y * k + dx, s * k, r * k
    i = s - 2 * r
    f = lambda v: f"{v:.3f}".rstrip("0").rstrip(".")
    return (f"M{f(x + r)},{f(y)}h{f(i)}a{f(r)},{f(r)} 0,0 1,{f(r)},{f(r)}v{f(i)}a{f(r)},{f(r)} 0,0 1,{f(-r)},{f(r)}"
            f"h{f(-i)}a{f(r)},{f(r)} 0,0 1,{f(-r)},{f(-r)}v{f(-i)}a{f(r)},{f(r)} 0,0 1,{f(r)},{f(-r)}z")


def plus_path(k=1.0, dx=0.0, half=5):
    cx, cy = (PLUS_TILE[0] + S / 2) * k + dx, (PLUS_TILE[1] + S / 2) * k + dx
    h = half * k
    f = lambda v: f"{v:.3f}".rstrip("0").rstrip(".")
    return f"M{f(cx)},{f(cy - h)}v{f(2 * h)}M{f(cx - h)},{f(cy)}h{f(2 * h)}"


def vec(w, vw, body, aapt=False):
    ns = ' xmlns:aapt="http://schemas.android.com/aapt"' if aapt else ""
    return (f'<?xml version="1.0" encoding="utf-8"?>\n<!-- tools/icon/apply_c.py 로 만든 파일 (E1 아이콘 C: 앱 격자 + 더하기) -->\n'
            f'<vector xmlns:android="http://schemas.android.com/apk/res/android"{ns}\n'
            f'    android:width="{w}dp" android:height="{w}dp"\n    android:viewportWidth="{vw}" android:viewportHeight="{vw}">\n{body}</vector>\n')


def fill(d, color, alpha=None):
    a = f' android:fillAlpha="{alpha}"' if alpha is not None else ""
    return f'    <path android:fillColor="{color}"{a} android:pathData="{d}" />\n'


def stroke(d, color, width):
    return (f'    <path android:strokeColor="{color}" android:strokeWidth="{width}" android:strokeLineCap="round"\n'
            f'        android:pathData="{d}" />\n')


def gradient_fill(d, x1, y1, x2, y2):
    return (f'    <path android:pathData="{d}">\n        <aapt:attr name="android:fillColor">\n'
            f'            <gradient android:type="linear" android:startX="{x1}" android:startY="{y1}" android:endX="{x2}" android:endY="{y2}"\n'
            f'                android:startColor="{G1}" android:endColor="{G2}" />\n        </aapt:attr>\n    </path>\n')


def foreground():
    body = "".join(fill(tile_path(x, y), WHITE) for x, y in TILES)
    body += fill(tile_path(*PLUS_TILE), MINT)
    body += stroke(plus_path(), WHITE, 3)
    return vec(108, 108, body)


def monochrome():
    # 단색 아이콘은 알파만 쓰인다: '+' 칸은 타일 없이 굵은 '+' 만 (구멍 대신)
    body = "".join(fill(tile_path(x, y), WHITE) for x, y in TILES)
    body += stroke(plus_path(half=7), WHITE, 4.5)
    return vec(108, 108, body)


def background():
    return vec(108, 108, gradient_fill("M0,0h108v108h-108z", 0, 0, 108, 108), aapt=True)


def in_app_logo():
    # 72 기준: 적응형 아이콘이 보이는 부분(18..90)을 둥근 사각으로
    body = gradient_fill(tile_path(0, 0, s=72, r=18), 0, 0, 72, 72)
    body += "".join(fill(tile_path(x, y, dx=-18), WHITE) for x, y in TILES)
    body += fill(tile_path(*PLUS_TILE, dx=-18), MINT)
    body += stroke(plus_path(dx=-18), WHITE, 3)
    return vec(72, 72, body, aapt=True)


def qs_tile():
    # 24 기준: 108 의 31..77 격자를 24 의 가운데 약 21 폭으로 (단색 아이콘처럼 '+' 칸은 '+' 만)
    k = 24 / 46 * 0.8
    off = 12 - 54 * k
    body = "".join(fill(tile_path(x, y, k=k, dx=off), WHITE) for x, y in TILES)
    body += stroke(plus_path(k=k, dx=off, half=7), WHITE, 2)
    return vec(24, 24, body)


def store_png():
    svg = ('<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="18 18 72 72">'
           '<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8366FF"/>'
           '<stop offset="1" stop-color="#5333E0"/></linearGradient></defs>'
           '<rect x="0" y="0" width="108" height="108" fill="url(#g)"/>'
           + "".join(f'<rect x="{x}" y="{y}" width="20" height="20" rx="6" fill="#fff"/>' for x, y in TILES)
           + f'<rect x="{PLUS_TILE[0]}" y="{PLUS_TILE[1]}" width="20" height="20" rx="6" fill="#34D1A8"/>'
           + '<path d="M67,62v10M62,67h10" stroke="#fff" stroke-width="3" stroke-linecap="round"/></svg>')
    tmp = os.path.join(ROOT, "tools", "icon", "drafts", "store_icon.html")
    open(tmp, "w").write(f'<!doctype html><body style="margin:0">{svg}</body>')
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--window-size=512,512",
                    "--force-device-scale-factor=1", "--screenshot=" + os.path.join(ROOT, "store", "app_icon_512.png"),
                    "file://" + tmp], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def main():
    files = {
        "ic_launcher_background.xml": background(),
        "ic_logo_foreground.xml": foreground(),
        "ic_logo_monochrome.xml": monochrome(),
        "ic_logo.xml": in_app_logo(),
        "ic_tile.xml": qs_tile(),
    }
    for n, t in files.items():
        open(os.path.join(RES, n), "w").write(t)
        print("wrote", n)
    store_png()
    print("wrote store/app_icon_512.png")


if __name__ == "__main__":
    main()
