"""앱 안의 약관·개인정보처리방침(Docs.kt)을 그대로 웹페이지(docs-site/)로 만든다. 두 곳의 내용이 달라지지 않게.
한국어(TERMS, PRIVACY)와 영어 번역본(TERMS_EN, PRIVACY_EN)을 함께 만들고, 각 페이지에 서로 오가는 링크를 단다.
사용: python3 -I tools/store/make_legal_html.py app/src/main/java/kr/yeoreogae/ui/settings/Docs.kt docs-site"""
import html, re, sys
src = open(sys.argv[1], encoding="utf-8").read()
out = sys.argv[2]
consts = dict(re.findall(r'const val (\w+) = "([^"]*)"', src))
def body(name):
    t = re.search(r'private val %s = """(.*?)"""\.trimIndent\(\)' % name, src, re.S).group(1)
    lines = t.split("\n")
    ind = min(len(l) - len(l.lstrip()) for l in lines if l.strip())
    t = "\n".join(l[ind:] for l in lines).strip()
    return re.sub(r"\$(\w+)", lambda m: consts.get(m.group(1), m.group(0)), t)
PAGE = """<!doctype html><html lang="{lang}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{title} - {app}</title><style>body{{font-family:-apple-system,"Apple SD Gothic Neo","Noto Sans KR",sans-serif;max-width:720px;margin:40px auto;padding:0 20px;line-height:1.7;color:#1c1830;background:#f7f5fc}}
h1{{color:#6a4df4}}pre{{white-space:pre-wrap;font-family:inherit;background:#fff;padding:24px;border-radius:16px}}a{{color:#6a4df4}}</style></head>
<body>{alt}<h1>{title}</h1><pre>{body}</pre><p><a href="index.html">{home}</a></p></body></html>"""
KO = dict(lang="ko", app="여러개", home="여러개 문서 목록")
EN = dict(lang="en", app="Multi Apps", home="Multi Apps documents")
def alt(href, label, lang):
    return f'<p><a href="{href}" hreflang="{lang}" lang="{lang}">{label}</a></p>'
for base, name, ko_title, en_title in (("privacy", "PRIVACY", "개인정보처리방침", "Privacy Policy"), ("terms", "TERMS", "이용약관", "Terms of Service")):
    open(f"{out}/{base}.html", "w", encoding="utf-8").write(PAGE.format(
        title=ko_title, body=html.escape(body(name)), alt=alt(f"{base}-en.html", "English", "en"), **KO))
    open(f"{out}/{base}-en.html", "w", encoding="utf-8").write(PAGE.format(
        title=en_title, body=html.escape(body(name + "_EN")), alt=alt(f"{base}.html", "한국어", "ko"), **EN))
open(f"{out}/index.html", "w", encoding="utf-8").write(
    PAGE.format(title="여러개", body="", alt="", **KO).replace("<pre></pre>",
    '<p>앱 하나를 여러 계정으로 따로 쓰는 안드로이드 앱</p><ul><li><a href="privacy.html">개인정보처리방침</a></li><li><a href="terms.html">이용약관</a></li></ul>'
    '<p lang="en">Multi Apps (English): <a href="privacy-en.html">Privacy Policy</a> · <a href="terms-en.html">Terms of Service</a></p>'
    f'<p>문의: {consts["EMAIL"]} · 운영자: {consts["DEVELOPER"]}</p>'))
print("ok")
