# 문자열을 14개 언어에 한 번에 넣는다: python3 -I tools/i18n/add_strings.py tools/i18n/<묶음>.json
# JSON: {"file": "strings_screens.xml", "strings": {"<이름>": {"": 영어, "ko": ..., "ja": ..., ...}}}
# 언어 키는 values 폴더 접미사 (ko, ja, zh-rTW, de, es, pt-rBR, fr, it, ru, tr, vi, th, in). 이미 있는 이름은 값을 바꾼다.
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LOCS = ['', 'ko', 'ja', 'zh-rTW', 'de', 'es', 'pt-rBR', 'fr', 'it', 'ru', 'tr', 'vi', 'th', 'in']


def esc(t):
    return t.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'").replace('"', '\\"').replace('\n', '\\n')


spec = json.loads(Path(sys.argv[1]).read_text(encoding='utf-8'))
for name, vals in spec['strings'].items():
    missing = [l for l in LOCS if l not in vals]
    assert not missing, f"{name}: missing {missing}"
for loc in LOCS:
    p = ROOT / f'app/src/main/res/values{"-" + loc if loc else ""}' / spec['file']
    s = p.read_text(encoding='utf-8')
    for name, vals in spec['strings'].items():
        line = f'    <string name="{name}">{esc(vals[loc])}</string>'
        pat = re.compile(rf'^\s*<string name="{re.escape(name)}">.*?</string>$', re.M)
        if pat.search(s):
            s = pat.sub(lambda _: line, s, count=1)
        else:
            s = s.replace('</resources>', line + '\n</resources>')
    p.write_text(s, encoding='utf-8')
print('ok', len(spec['strings']), 'strings x', len(LOCS))
