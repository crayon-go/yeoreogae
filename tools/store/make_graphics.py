"""Play 스토어 대표 이미지(1024x500, 한국어·영어)를 새 아이콘(E1 C: 앱 격자 + 민트 더하기) 모양으로 그린다.
앱 아이콘 512 는 tools/icon/apply_c.py 가 만든다.

사용: python3 -I tools/store/make_graphics.py store
"""
import sys
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1]
FONT = "/System/Library/Fonts/AppleSDGothicNeo.ttc"
G1, G2 = (0x83, 0x66, 0xFF), (0x53, 0x33, 0xE0)
MINT = (0x34, 0xD1, 0xA8)
W, H = 1024, 500
SS = 2  # 두 배로 그려서 줄인다 (모서리 매끄럽게)


def gradient(w, h):
    """왼쪽 위 → 오른쪽 아래 대각선 그라데이션"""
    img = Image.new("RGB", (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (x / w * 0.6 + y / h * 0.4)
            px[x, y] = tuple(round(a + (b - a) * t) for a, b in zip(G1, G2))
    return img


def grid(d, ox, oy, u, alpha_layer=None):
    """앱 격자: 108 기준 타일 20, 모서리 6, 간격 6 (31..77). (ox, oy) = 격자 왼쪽 위, u = 1 단위 픽셀"""
    for i, (x, y) in enumerate(((0, 0), (26, 0), (0, 26), (26, 26))):
        box = [ox + x * u, oy + y * u, ox + (x + 20) * u, oy + (y + 20) * u]
        d.rounded_rectangle(box, radius=6 * u, fill=MINT if i == 3 else (255, 255, 255))
    cx, cy, h, sw = ox + 36 * u, oy + 36 * u, 5 * u, 3 * u
    d.line([cx, cy - h, cx, cy + h], fill="white", width=round(sw))
    d.line([cx - h, cy, cx + h, cy], fill="white", width=round(sw))
    for px, py in ((cx, cy - h), (cx, cy + h), (cx - h, cy), (cx + h, cy)):
        d.ellipse([px - sw / 2, py - sw / 2, px + sw / 2, py + sw / 2], fill="white")


def faint_tiles(img):
    """배경에 크고 옅은 타일 (오른쪽 위·아래)"""
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    u = SS
    for x, y, s in ((860, -70, 230), (930, 300, 170), (-60, 400, 150)):
        d.rounded_rectangle([x * u, y * u, (x + s) * u, (y + s) * u], radius=s * 0.3 * u, fill=(255, 255, 255, 22))
    img.paste(layer, (0, 0), layer)


def make(title, line1, line2, path, title_size=96, sub_size=38):
    img = gradient(W * SS, H * SS).convert("RGBA")
    faint_tiles(img)
    d = ImageDraw.Draw(img)
    # 격자 46 단위 → 230px
    u = 5.0 * SS
    grid(d, 110 * SS, (H * SS - 46 * u) / 2, u)
    t = ImageFont.truetype(FONT, title_size * SS, index=6)   # Bold
    s = ImageFont.truetype(FONT, sub_size * SS, index=4)     # SemiBold
    x = 430 * SS
    d.text((x, 140 * SS), title, font=t, fill="white")
    d.text((x + 4 * SS, 268 * SS), line1, font=s, fill=(255, 255, 255, 215))
    d.text((x + 4 * SS, 322 * SS), line2, font=s, fill=(0xA8, 0xF5, 0xDE))
    for txt, f, yy in ((title, t, 140), (line1, s, 268), (line2, s, 322)):
        assert d.textbbox((x, yy * SS), txt, font=f)[2] < (W - 40) * SS, txt
    img.convert("RGB").resize((W, H), Image.LANCZOS).save(path)


make("여러개", "앱 하나를 여러 개처럼", "계정마다 따로 로그인", f"{OUT}/feature_graphic_1024x500.png")
make("Multi Apps", "One app, many accounts", "Separate sign-in per space", f"{OUT}/feature_graphic_1024x500_en.png",
     title_size=88, sub_size=36)
print("ok")
