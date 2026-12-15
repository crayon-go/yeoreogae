"""raw 화면 캡처를 Play 규격(1080x1920, 9:16) 홍보용 스크린샷으로 만든다.
사용: python3 -I tools/store/make_screenshots.py <raw 폴더> <출력 폴더> [ko|en|<Play 언어 코드>] [tablet]
tablet: 태블릿용 1440x2560(9:16, 7인치·10인치 칸 둘 다 맞음). raw 는 capture_raw.py --tablet 로 찍은 1600x2560
ko·en 밖의 언어는 store/i18n/<코드>.json 의 shots 문구를 쓴다 (예: ja-JP, zh-TW, es-419, pt-BR, de-DE, fr-FR, it-IT, ru-RU, id, vi, th, tr-TR)
raw 는 Play 판(광고 있는 판) 문구로 찍는다 — 환영 화면에 '광고 없음' 이 나오는 개인판 캡처는 쓰지 않는다."""
import glob
import json
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter

RAW, OUT = sys.argv[1], sys.argv[2]
LANG = sys.argv[3] if len(sys.argv) > 3 else "ko"
TABLET = len(sys.argv) > 4 and sys.argv[4] == "tablet"
FONT = "/System/Library/Fonts/AppleSDGothicNeo.ttc"
# 태블릿은 휴대전화 판(1080x1920)을 그대로 4/3 배 (같은 9:16)
S = 4 / 3 if TABLET else 1
W, H = round(1080 * S), round(1920 * S)


def k(v):
    return round(v * S)
SHOTS_KO = [
    ("home", "같은 앱을\n계정마다 따로", "업무용·개인용을 오갈 때 로그아웃하지 마세요", (0xF7, 0xF5, 0xFC), False),
    ("create", "앱을 고르고\n개수만 정하면 끝", "공간은 빈 상태로 시작해 처음부터 따로 로그인해요", (0xF7, 0xF5, 0xFC), False),
    ("sheet", "바로가기·알림도\n공간마다", "홈 화면에서 바로 열고, 알림은 공간 이름과 함께", (0xF7, 0xF5, 0xFC), False),
    ("home_dark", "밤에는\n어두운 화면으로", "기기 설정을 따르거나 직접 고를 수 있어요", (0x11, 0x0F, 0x17), True),
    # 1.4.0 부터 광고가 있으므로 '광고 없이' 는 쓰지 않는다. 광고 SDK 가 광고 데이터를 모으므로(데이터 보안 신고) '개인정보를 모으지 않음' 도 쓰지 않는다
    ("welcome", "가입 없이\n내 기기 안에만", "공간과 로그인 정보는 기기에만 둬요", (0xF7, 0xF5, 0xFC), False),
]
SHOTS_EN = [
    ("home", "Same app,\nseparate accounts", "Stop logging out to switch between work and personal", (0xF7, 0xF5, 0xFC), False),
    ("create", "Pick an app,\nchoose how many", "Each space starts empty, so you sign in separately", (0xF7, 0xF5, 0xFC), False),
    ("sheet", "Shortcuts & alerts\nfor every space", "Open from home; alerts show which space", (0xF7, 0xF5, 0xFC), False),
    ("home_dark", "Easy on the eyes\nat night", "Follow your device setting or pick a theme yourself", (0x11, 0x0F, 0x17), True),
    ("welcome", "No sign-up.\nStays on your phone", "Spaces and sign-ins stay on your device", (0xF7, 0xF5, 0xFC), False),
]
BG, BG_DARK = (0xF7, 0xF5, 0xFC), (0x11, 0x0F, 0x17)
if LANG == "en":
    SHOTS = SHOTS_EN
elif LANG == "ko":
    SHOTS = SHOTS_KO
else:
    data = json.load(open(Path(__file__).resolve().parents[2] / "store/i18n" / f"{LANG}.json", encoding="utf-8"))
    SHOTS = [(s["id"], s["title"], s["sub"], BG_DARK if s["id"] == "home_dark" else BG, s["id"] == "home_dark")
             for s in data["shots"]]


def fonts(size_title, size_sub):
    """언어마다 글자가 다 있는 글꼴 (AppleSDGothicNeo 는 한국어·영어만 충분)"""
    lang = LANG.split("-")[0]
    if lang == "ja":
        return (ImageFont.truetype("/System/Library/Fonts/ヒラギノ角ゴシック W7.ttc", size_title),
                ImageFont.truetype("/System/Library/Fonts/ヒラギノ角ゴシック W4.ttc", size_sub))
    if lang == "zh":
        pf = glob.glob("/System/Library/AssetsV2/*/*/AssetData/PingFang.ttc")
        if pf:  # 10 = PingFang TC Semibold, 2 = TC Regular
            return ImageFont.truetype(pf[0], size_title, index=10), ImageFont.truetype(pf[0], size_sub, index=2)
        return (ImageFont.truetype("/System/Library/Fonts/STHeiti Medium.ttc", size_title),
                ImageFont.truetype("/System/Library/Fonts/STHeiti Light.ttc", size_sub))
    if lang == "th":
        f = "/System/Library/Fonts/Supplemental/SukhumvitSet.ttc"
        return ImageFont.truetype(f, size_title, index=5), ImageFont.truetype(f, size_sub, index=2)
    if lang in ("ko", "en"):
        return ImageFont.truetype(FONT, size_title, index=6), ImageFont.truetype(FONT, size_sub, index=2)
    # 라틴(악센트·베트남어·튀르키예어)·키릴
    t = ImageFont.truetype("/System/Library/Fonts/SFNS.ttf", size_title)
    t.set_variation_by_name("Bold")
    u = ImageFont.truetype("/System/Library/Fonts/SFNS.ttf", size_sub)
    u.set_variation_by_name("Regular")
    return t, u


MAXW = W - k(180)
TOOLS = Path(__file__).resolve().parent
CHECK = TOOLS.parents[0] / "screenshots" / "check"


def coretext(text, font, size, rgb, spacing):
    """태국어: Pillow(raqm 없음)는 성조 부호를 잘못 놓으므로 macOS CoreText 로 그린 그림을 쓴다"""
    import subprocess
    CHECK.mkdir(parents=True, exist_ok=True)
    out = CHECK / "_ct.png"
    subprocess.run(["swift", str(TOOLS / "render_text.swift"), font, str(size), "%02X%02X%02X" % rgb, str(spacing),
                    str(out), text.replace("\n", "\\n")], check=True)
    im = Image.open(out).convert("RGBA")
    return im.crop(im.getbbox())  # 줄 높이 여백을 잘라 글자만 남긴다

for i, (name, title, sub, bg, dark) in enumerate(SHOTS, 1):
    c = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(c)
    ink = (0xF1, 0xEE, 0xF9) if dark else (0x1C, 0x18, 0x30)
    subc = (0xAA, 0xA4, 0xC0) if dark else (0x6F, 0x69, 0x87)
    if LANG.split("-")[0] == "th":
        size = k(86)
        while True:
            t_img = coretext(title, "SukhumvitSet-Bold", size, ink, 0)
            if t_img.width <= MAXW or size <= k(56):
                break
            size -= 4
        c.paste(t_img, (k(90), k(130)), t_img)
        title_h = k(130) + t_img.height
        ss = k(38)
        while True:
            s_img = coretext(sub, "SukhumvitSet-Text", ss, subc, 0)
            if s_img.width <= MAXW or ss <= k(28):
                break
            ss -= 2
        c.paste(s_img, (k(92), max(k(340), title_h + k(34))), s_img)
    else:
        # 제목이 넓으면 글자를 줄인다
        size = k(86)
        title_f, sub_f = fonts(size, k(38))
        while max(d.textlength(t, font=title_f) for t in title.split("\n")) > MAXW and size > k(56):
            size -= 2
            title_f, _ = fonts(size, k(38))
        d.multiline_text((k(90), k(120)), title, font=title_f, fill=ink, spacing=k(18))
        # 부제: 띄어쓰기가 있으면 단어 단위로 두 줄까지, 없으면(일본어·중국어·태국어) 글자를 줄인다
        if " " in sub.strip():
            lines, cur = [], ""
            for w in sub.split(" "):
                t = (cur + " " + w).strip()
                if d.textlength(t, font=sub_f) > MAXW and cur:
                    lines.append(cur); cur = w
                else:
                    cur = t
            lines.append(cur)
        else:
            ss = k(38)
            while d.textlength(sub, font=sub_f) > MAXW and ss > k(28):
                ss -= 1
                _, sub_f = fonts(size, ss)
            lines = [sub]
        if len(lines) > 2:
            raise SystemExit(f"{name}: subtitle too long ({len(lines)} lines): {sub}")
        title_h = d.multiline_textbbox((k(90), k(120)), title, font=title_f, spacing=k(18))[3]
        sy = max(k(360), title_h + k(28)) if len(lines) == 1 else title_h + k(22)
        for j, ln in enumerate(lines):
            d.text((k(92), sy + j * k(50)), ln, font=sub_f, fill=subc)
    shot = Image.open(f"{RAW}/{name}.png").convert("RGB")
    # 태블릿 화면(10:16)은 휴대전화보다 넓어 조금 더 크게 두고, 아래가 덜 잘리게 한다
    sw = k(840) if TABLET else 760
    sh = int(shot.height * sw / shot.width)
    shot = shot.resize((sw, sh), Image.LANCZOS)
    x, y = (W - sw) // 2, k(470)
    r = k(40) if TABLET else 56
    # 그림자 + 둥근 모서리 화면
    shadow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(shadow).rounded_rectangle([x, y + k(16), x + sw, y + sh + k(16)], r, fill=110 if not dark else 60)
    c.paste((0x6A, 0x4D, 0xF4) if not dark else (0, 0, 0), (0, 0), shadow.filter(ImageFilter.GaussianBlur(k(28))))
    mask = Image.new("L", (sw, sh), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, sw, sh], r, fill=255)
    c.paste(shot, (x, y), mask)   # 아래쪽은 캔버스 밖으로 잘림
    c.save(f"{OUT}/{i:02d}_{name}.png")
print("ok")
