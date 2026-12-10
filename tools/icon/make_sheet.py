"""앱 아이콘 시안 비교표 (E1).

각 시안은 적응형 아이콘처럼 108×108 배경 + 앞그림으로 만든다 (안전 영역: 가운데 지름 66).
여러 모양 마스크(원·스퀴클·둥근 사각), 작은 크기, 밝은/어두운 배경화면, 테마 아이콘(단색)으로 보여 준다.

    python3 -I tools/icon/make_sheet.py   → store/icon_drafts/sheet.png, 시안별 512 PNG
"""
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "store", "icon_drafts")
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

P1, P2, P3 = "#6A4DF4", "#9A85FF", "#C9BDFF"
GRAD = '<linearGradient id="g{id}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8366FF"/><stop offset="1" stop-color="#5333E0"/></linearGradient>'
MINT = "#34D1A8"


def rr(x, y, w, h, r, fill, op=1.0, extra=""):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" fill-opacity="{op}" {extra}/>'


# 시안마다 (이름, 설명, 배경 SVG, 앞그림 SVG(색), 앞그림 SVG(단색, c=색, k=구멍색))
def current():
    fg = (rr(43, 30, 36, 36, 9, P3) + rr(37, 36, 36, 36, 9, P2) + rr(31, 42, 36, 36, 9, P1))
    mono = lambda c, k: rr(43, 30, 36, 36, 9, c, .35) + rr(37, 36, 36, 36, 9, c, .6) + rr(31, 42, 36, 36, 9, c)
    return ("지금", "흰 바탕 + 보라 카드 세 장", '<rect width="108" height="108" fill="#fff"/>', fg, mono)


def a():
    fg = rr(44, 30, 32, 32, 9, "#fff", .32) + rr(38, 37, 32, 32, 9, "#fff", .58) + rr(32, 44, 32, 32, 9, "#fff")
    mono = lambda c, k: rr(44, 30, 32, 32, 9, c, .32) + rr(38, 37, 32, 32, 9, c, .58) + rr(32, 44, 32, 32, 9, c)
    return ("A. 겹친 카드", "지금 모양을 뒤집어 보라 바탕에 흰 카드로 (가장 덜 바뀜)", '<rect width="108" height="108" fill="url(#g{id})"/>', fg, mono)


def b():
    two = '<path d="M64.6,36.8a3.7,3.7 0 1 1 6.3,2.7L64.6,45.4H71.6" fill="none" stroke="{s}" stroke-width="2.7" stroke-linecap="round" stroke-linejoin="round"/>'
    def body(c, k, badge, ring):
        return (rr(39, 29, 36, 36, 10, c, .42) + rr(31, 39, 38, 38, 11, c)
                + f'<circle cx="68" cy="41" r="12.5" fill="{ring}"/><circle cx="68" cy="41" r="10" fill="{badge}"/>'
                + two.format(s=c if badge != c else k))
    fg = body("#fff", None, MINT, "#6A4DF4")
    mono = lambda c, k: body(c, k, c, k)
    return ("B. 번호 배지", "앱 위에 번호 배지 '2' (앱 화면의 공간 번호와 같은 말)", '<rect width="108" height="108" fill="url(#g{id})"/>', fg, mono)


def c():
    def body(c, k, plus_bg, plus_op):
        s = rr(31, 31, 20, 20, 6, c) + rr(57, 31, 20, 20, 6, c) + rr(31, 57, 20, 20, 6, c)
        s += rr(57, 57, 20, 20, 6, plus_bg, plus_op)
        s += f'<path d="M67,62v10M62,67h10" stroke="{c if plus_bg != c else k}" stroke-width="3" stroke-linecap="round"/>'
        return s
    fg = body("#fff", None, MINT, 1)
    mono = lambda c, k: body(c, k, c, .45)
    return ("C. 앱 격자 + 더하기", "앱 세 개와 '+' 하나 = 앱을 여러 개로 늘린다", '<rect width="108" height="108" fill="url(#g{id})"/>', fg, mono)


def d():
    lens = "M54,39.58A17,17 0 0 1 54,68.42A17,17 0 0 1 54,39.58z"
    def body(c, lens_fill, lens_op):
        return (f'<circle cx="45" cy="54" r="17" fill="{c}"/>'
                f'<circle cx="63" cy="54" r="17" fill="{c}" fill-opacity=".55"/>'
                f'<path d="{lens}" fill="{lens_fill}" fill-opacity="{lens_op}"/>')
    fg = body("#fff", MINT, 1)
    mono = lambda c, k: body(c, k, .5)
    return ("D. 겹친 두 원", "폰 하나에 나 둘 — 겹친 부분이 '같은 앱'", '<rect width="108" height="108" fill="url(#g{id})"/>', fg, mono)


DRAFTS = [current(), a(), b(), c(), d()]
MASKS = {
    "원": '<circle cx="54" cy="54" r="36"/>',
    "스퀴클": '<path d="M54,18C84,18 90,24 90,54S84,90 54,90 18,84 18,54 24,18 54,18z"/>',
    "둥근 사각": '<rect x="18" y="18" width="72" height="72" rx="16"/>',
}


def icon(i, kind, size, mask="원", mono=None):
    """kind: color | mono. mono=(배경색, 앞색)"""
    name, _, bg, fg, mfg = DRAFTS[i]
    uid = f"{i}{kind}{size}{abs(hash(mask)) % 997}{abs(hash(mono)) % 997}"
    if kind == "mono":
        mb, mf = mono
        bg_s, fg_s = f'<rect width="108" height="108" fill="{mb}"/>', mfg(mf, mb)
    else:
        bg_s, fg_s = bg.format(id=uid), fg
    return (f'<svg width="{size}" height="{size}" viewBox="18 18 72 72" xmlns="http://www.w3.org/2000/svg">'
            f'<defs>{GRAD.format(id=uid)}<clipPath id="m{uid}">{MASKS[mask]}</clipPath></defs>'
            f'<g clip-path="url(#m{uid})">{bg_s}{fg_s}</g></svg>')


def full(i, size=512):
    """마스크 없는 108 전체 (적응형 아이콘 원본 확인용)"""
    _, _, bg, fg, _ = DRAFTS[i]
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 108 108" xmlns="http://www.w3.org/2000/svg">'
            f'<defs>{GRAD.format(id="full")}</defs>{bg.format(id="full")}{fg}</svg>')


def sheet():
    rows = []
    for i, (name, desc, *_ ) in enumerate(DRAFTS):
        cells = "".join(f'<div class="c">{icon(i, "color", 132, m)}<span>{m}</span></div>' for m in MASKS)
        small_l = "".join(icon(i, "color", s, "원") for s in (72, 48, 36))
        small_d = "".join(icon(i, "color", s, "스퀴클") for s in (72, 48, 36))
        themed_l = icon(i, "mono", 72, "원", ("#E9E1FF", "#3B2A8C"))
        themed_d = icon(i, "mono", 72, "원", ("#2A2440", "#D5CCFF"))
        rows.append(f'''<div class="row"><div class="t"><b>{name}</b><p>{desc}</p></div>{cells}
          <div class="w light"><div class="g">{small_l}</div><span>밝은 배경</span></div>
          <div class="w dark"><div class="g">{small_d}</div><span>어두운 배경</span></div>
          <div class="w light"><div class="g">{themed_l}{themed_d}</div><span>테마 아이콘</span></div></div>''')
    return f'''<!doctype html><meta charset="utf-8"><style>
      body{{margin:0;padding:32px;background:#F4F2FA;font-family:-apple-system,"Apple SD Gothic Neo",sans-serif;width:1700px}}
      h1{{font-size:28px;margin:0 0 20px}}
      .row{{display:flex;align-items:center;gap:22px;background:#fff;border-radius:22px;padding:18px 22px;margin-bottom:16px}}
      .t{{width:250px}} .t b{{font-size:24px}} .t p{{margin:6px 0 0;color:#666;font-size:16px;line-height:1.4}}
      .c{{display:flex;flex-direction:column;align-items:center;gap:6px}} span{{font-size:13px;color:#888}}
      .w{{display:flex;flex-direction:column;align-items:center;gap:6px}}
      .g{{display:flex;align-items:center;gap:14px;padding:16px 18px;border-radius:16px}}
      .light .g{{background:linear-gradient(135deg,#FCE9D8,#DDE8FF)}} .dark .g{{background:linear-gradient(135deg,#1C2233,#3A2E4F)}}
    </style><h1>여러개 / Multi Apps 아이콘 시안</h1>{"".join(rows)}'''


def shot(html_path, png, w, h):
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--window-size={w},{h}",
                    "--force-device-scale-factor=1", f"--screenshot={png}", "file://" + html_path],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def main():
    os.makedirs(OUT, exist_ok=True)
    tmp = os.path.join(ROOT, "tools", "icon", "drafts")
    os.makedirs(tmp, exist_ok=True)
    p = os.path.join(tmp, "sheet.html")
    open(p, "w").write(sheet())
    shot(p, os.path.join(OUT, "sheet.png"), 1764, 64 + 20 + len(DRAFTS) * 208)
    for i, d in enumerate(DRAFTS[1:], 1):
        key = d[0].split(".")[0]
        q = os.path.join(tmp, f"{key}.html")
        open(q, "w").write(f'<!doctype html><body style="margin:0">{icon(i, "color", 512, "원")}</body>')
        shot(q, os.path.join(OUT, f"draft_{key}.png"), 512, 512)
    print("ok", OUT)


if __name__ == "__main__":
    sys.exit(main())
