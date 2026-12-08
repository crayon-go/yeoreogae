"""Play 스토어용 앱 아이콘(512x512)과 대표 이미지(1024x500)를 로고 모양 그대로 그린다."""
import sys
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1]
FONT = "/System/Library/Fonts/AppleSDGothicNeo.ttc"
C1, C2, C3 = (0xC9, 0xBD, 0xFF), (0x9A, 0x85, 0xFF), (0x6A, 0x4D, 0xF4)  # 연보라 → 진보라
BG = (0xF7, 0xF5, 0xFC)

def logo(draw, ox, oy, unit):
    """ic_logo_foreground.xml 의 세 장 카드 (108 뷰포트 기준 좌표를 unit 배율로)"""
    for (x, y), c in (((42, 30), C1), ((36, 36), C2), ((30, 42), C3)):
        draw.rounded_rectangle(
            [ox + x * unit, oy + y * unit, ox + (x + 36) * unit, oy + (y + 36) * unit],
            radius=9 * unit, fill=c)

# 앱 아이콘: 흰 바탕 + 로고 (Play 가 모서리를 둥글게 자름)
s = 512
icon = Image.new("RGB", (s, s), "white")
u = s * 0.66 / 48  # 로고(48 단위 폭)가 아이콘의 66% 를 차지하게
logo(ImageDraw.Draw(icon), s / 2 - 54 * u, s / 2 - 54 * u, u)
icon.save(f"{OUT}/app_icon_512.png")

# 대표 이미지
w, h = 1024, 500
fg = Image.new("RGB", (w, h), BG)
d = ImageDraw.Draw(fg)
logo(d, 40, 20, 4.3)
title = ImageFont.truetype(FONT, 92, index=6)   # Bold
sub = ImageFont.truetype(FONT, 38, index=4)   # SemiBold
d.text((520, 150), "여러개", font=title, fill=(0x1C, 0x18, 0x30))
d.text((524, 265), "앱 하나를 여러 개처럼", font=sub, fill=(0x6F, 0x69, 0x87))
d.text((524, 318), "계정마다 따로 로그인", font=sub, fill=(0x6A, 0x4D, 0xF4))
fg.save(f"{OUT}/feature_graphic_1024x500.png")

# 영어 대표 이미지 (en-US 등록정보)
fg = Image.new("RGB", (w, h), BG)
d = ImageDraw.Draw(fg)
logo(d, 40, 20, 4.3)
title = ImageFont.truetype(FONT, 84, index=6)
sub = ImageFont.truetype(FONT, 36, index=4)
d.text((520, 155), "Multi Apps", font=title, fill=(0x1C, 0x18, 0x30))
d.text((524, 268), "One app, many accounts", font=sub, fill=(0x6F, 0x69, 0x87))
d.text((524, 320), "Separate sign-in per space", font=sub, fill=(0x6A, 0x4D, 0xF4))
assert d.textbbox((520, 155), "Multi Apps", font=title)[2] < w - 30
fg.save(f"{OUT}/feature_graphic_1024x500_en.png")
print("ok")
