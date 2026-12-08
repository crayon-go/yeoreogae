"""raw 화면 캡처를 Play 규격(1080x1920, 9:16) 홍보용 스크린샷으로 만든다.
사용: python3 -I tools/store/make_screenshots.py <raw 폴더> <출력 폴더> [ko|en]
raw 는 Play 판(광고 있는 판) 문구로 찍는다 — 환영 화면에 '광고 없음' 이 나오는 개인판 캡처는 쓰지 않는다."""
import sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter

RAW, OUT = sys.argv[1], sys.argv[2]
LANG = sys.argv[3] if len(sys.argv) > 3 else "ko"
FONT = "/System/Library/Fonts/AppleSDGothicNeo.ttc"
W, H = 1080, 1920
SHOTS_KO = [
    ("home", "같은 앱을\n계정마다 따로", "업무용·개인용을 오갈 때 로그아웃하지 마세요", (0xF7, 0xF5, 0xFC), False),
    ("create", "앱을 고르고\n개수만 정하면 끝", "공간은 빈 상태로 시작해 처음부터 따로 로그인해요", (0xF7, 0xF5, 0xFC), False),
    ("sheet", "바로가기·알림도\n공간마다", "홈 화면에서 바로 열고, 알림은 공간 이름과 함께", (0xF7, 0xF5, 0xFC), False),
    ("home_dark", "밤에는\n어두운 화면으로", "기기 설정을 따르거나 직접 고를 수 있어요", (0x11, 0x0F, 0x17), True),
    # 1.4.0 부터 광고가 있으므로 '광고 없이' 는 쓰지 않는다
    ("welcome", "가입 없이\n내 기기 안에만", "개인정보를 모으지 않고, 공간 데이터는 기기에만 둬요", (0xF7, 0xF5, 0xFC), False),
]
SHOTS_EN = [
    ("home", "Same app,\nseparate accounts", "Stop logging out to switch between work and personal", (0xF7, 0xF5, 0xFC), False),
    ("create", "Pick an app,\nchoose how many", "Each space starts empty, so you sign in separately", (0xF7, 0xF5, 0xFC), False),
    ("sheet", "Shortcuts & alerts\nfor every space", "Open from home; alerts show which space", (0xF7, 0xF5, 0xFC), False),
    ("home_dark", "Easy on the eyes\nat night", "Follow your device setting or pick a theme yourself", (0x11, 0x0F, 0x17), True),
    ("welcome", "No sign-up.\nStays on your phone", "No personal data collected; spaces stay on device", (0xF7, 0xF5, 0xFC), False),
]
SHOTS = SHOTS_EN if LANG == "en" else SHOTS_KO
title_f = ImageFont.truetype(FONT, 86, index=6)
sub_f = ImageFont.truetype(FONT, 38, index=2)

for i, (name, title, sub, bg, dark) in enumerate(SHOTS, 1):
    c = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(c)
    ink = (0xF1, 0xEE, 0xF9) if dark else (0x1C, 0x18, 0x30)
    subc = (0xAA, 0xA4, 0xC0) if dark else (0x6F, 0x69, 0x87)
    d.multiline_text((90, 120), title, font=title_f, fill=ink, spacing=18)
    # 한 줄에 안 들어가면 단어 단위로 두 줄로 (영어)
    lines, cur = [], ""
    for w in sub.split(" "):
        t = (cur + " " + w).strip()
        if d.textlength(t, font=sub_f) > W - 180 and cur:
            lines.append(cur); cur = w
        else:
            cur = t
    lines.append(cur)
    title_h = d.multiline_textbbox((90, 120), title, font=title_f, spacing=18)[3]
    sy = max(360, title_h + 28) if len(lines) == 1 else title_h + 22
    for k, ln in enumerate(lines):
        d.text((92, sy + k * 50), ln, font=sub_f, fill=subc)
    shot = Image.open(f"{RAW}/{name}.png").convert("RGB")
    sw = 760
    sh = int(shot.height * sw / shot.width)
    shot = shot.resize((sw, sh), Image.LANCZOS)
    x, y = (W - sw) // 2, 470
    # 그림자 + 둥근 모서리 화면
    shadow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(shadow).rounded_rectangle([x, y + 16, x + sw, y + sh + 16], 56, fill=110 if not dark else 60)
    c.paste((0x6A, 0x4D, 0xF4) if not dark else (0, 0, 0), (0, 0), shadow.filter(ImageFilter.GaussianBlur(28)))
    mask = Image.new("L", (sw, sh), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, sw, sh], 56, fill=255)
    c.paste(shot, (x, y), mask)   # 아래쪽은 캔버스 밖으로 잘림
    c.save(f"{OUT}/{i:02d}_{name}.png")
print("ok")
