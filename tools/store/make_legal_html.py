"""앱 안의 약관·개인정보처리방침(Docs.kt)을 그대로 웹페이지(docs-site/)로 만든다. 두 곳의 내용이 달라지지 않게."""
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
PAGE = """<!doctype html><html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{title} - 여러개</title><style>body{{font-family:-apple-system,"Apple SD Gothic Neo","Noto Sans KR",sans-serif;max-width:720px;margin:40px auto;padding:0 20px;line-height:1.7;color:#1c1830;background:#f7f5fc}}
h1{{color:#6a4df4}}pre{{white-space:pre-wrap;font-family:inherit;background:#fff;padding:24px;border-radius:16px}}a{{color:#6a4df4}}</style></head>
<body><h1>{title}</h1><pre>{body}</pre><p><a href="index.html">여러개 문서 목록</a></p></body></html>"""
for fname, name, title in (("privacy.html", "PRIVACY", "개인정보처리방침"), ("terms.html", "TERMS", "이용약관")):
    open(f"{out}/{fname}", "w", encoding="utf-8").write(PAGE.format(title=title, body=html.escape(body(name))))
open(f"{out}/index.html", "w", encoding="utf-8").write(
    PAGE.format(title="여러개", body="").replace("<pre></pre>",
    '<p>앱 하나를 여러 계정으로 따로 쓰는 안드로이드 앱</p><ul><li><a href="privacy.html">개인정보처리방침</a></li><li><a href="terms.html">이용약관</a></li></ul>'
    f'<p>문의: {consts["EMAIL"]} · 운영자: {consts["DEVELOPER"]}</p>'))
print("ok")
