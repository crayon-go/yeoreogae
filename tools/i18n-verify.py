"""언어별 문자열 파일 검사: python3 -I tools/i18n-verify.py <qualifier> [<qualifier> ...]

예) ja zh-rTW es pt-rBR de fr it in vi th tr ru ko
- XML 이 읽히는지, 영어(values/)와 키가 같은지
- %1$s 같은 자리표시자가 영어와 같은지
- plurals 에 그 언어가 쓰는 수량 종류가 다 있는지
- 엔진(engine/Bcore) yrg_* 문자열도 같은 방식으로 확인
"""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APP = ROOT / "app/src/main/res"
ENGINE = ROOT / "engine/Bcore/src/main/res"
FILES = ["strings.xml", "strings_common.xml", "strings_home.xml", "strings_screens.xml", "strings_docs.xml"]
PH = re.compile(r"%(\d+\$)?[sd]")

PLURALS = {
    "ja": {"other"}, "zh": {"other"}, "th": {"other"}, "vi": {"other"}, "in": {"other"}, "id": {"other"}, "ko": {"other"},
    "de": {"one", "other"}, "tr": {"one", "other"},
    "fr": {"one", "many", "other"}, "es": {"one", "many", "other"}, "it": {"one", "many", "other"}, "pt": {"one", "many", "other"},
    "ru": {"one", "few", "many", "other"},
}


def load(path):
    """name -> ('string', text) | ('plurals', {qty: text}) | ('array', [texts])"""
    out = {}
    if not path.exists():
        return out
    root = ET.parse(path).getroot()
    for e in root:
        if e.get("translatable") == "false":
            continue
        n = e.get("name")
        if e.tag == "string":
            out[n] = ("string", "".join(e.itertext()))
        elif e.tag == "plurals":
            out[n] = ("plurals", {i.get("quantity"): "".join(i.itertext()) for i in e})
        elif e.tag == "string-array":
            out[n] = ("array", ["".join(i.itertext()) for i in e])
    return out


def phs(text):
    return sorted(m.group(0) for m in PH.finditer(text))


def bad_escape(text):
    # 이스케이프 안 된 아포스트로피·따옴표 (Android 리소스 컴파일 오류)
    return re.search(r"(?<!\\)'", text) is not None


def check(base_dir, q, files, problems, label):
    for f in files:
        en_path, tr_path = base_dir / "values" / f, base_dir / f"values-{q}" / f
        try:
            en = load(en_path)
        except ET.ParseError as e:
            problems.append(f"{label}/{f}: English parse error {e}")
            continue
        if not en:
            continue
        if not tr_path.exists():
            problems.append(f"{label}/values-{q}/{f}: missing file")
            continue
        try:
            tr = load(tr_path)
        except ET.ParseError as e:
            problems.append(f"{label}/values-{q}/{f}: XML parse error {e}")
            continue
        for k in en.keys() - tr.keys():
            problems.append(f"{label}/values-{q}/{f}: missing key {k}")
        for k in tr.keys() - en.keys():
            problems.append(f"{label}/values-{q}/{f}: extra key {k}")
        lang = q.split("-")[0]
        for k in en.keys() & tr.keys():
            (et, ev), (tt, tv) = en[k], tr[k]
            if et != tt:
                problems.append(f"{label}/values-{q}/{f}: {k} type {tt} != {et}")
                continue
            if et == "string":
                if phs(ev) != phs(tv):
                    problems.append(f"{label}/values-{q}/{f}: {k} placeholders {phs(tv)} != {phs(ev)}")
                if bad_escape(tv):
                    problems.append(f"{label}/values-{q}/{f}: {k} unescaped apostrophe")
                if not tv.strip():
                    problems.append(f"{label}/values-{q}/{f}: {k} empty")
            elif et == "plurals":
                need = PLURALS.get(lang, {"one", "other"})
                if not need <= set(tv):
                    problems.append(f"{label}/values-{q}/{f}: {k} needs quantities {sorted(need)} has {sorted(tv)}")
                ref = phs(ev.get("other", ""))
                for qty, t in tv.items():
                    # one 에서 숫자를 생략하는 언어가 있으니 %d 없는 것은 허용, 그 밖의 자리표시자는 같아야 함
                    if [p for p in phs(t) if not p.endswith("d")] != [p for p in ref if not p.endswith("d")]:
                        problems.append(f"{label}/values-{q}/{f}: {k}[{qty}] placeholders {phs(t)} vs {ref}")
                    if bad_escape(t):
                        problems.append(f"{label}/values-{q}/{f}: {k}[{qty}] unescaped apostrophe")
            elif et == "array":
                if len(ev) != len(tv):
                    problems.append(f"{label}/values-{q}/{f}: {k} array size {len(tv)} != {len(ev)}")


def main():
    qs = sys.argv[1:]
    if not qs:
        print(__doc__)
        sys.exit(2)
    total = 0
    for q in qs:
        problems = []
        check(APP, q, FILES, problems, "app")
        check(ENGINE, q, ["strings.xml"], problems, "engine")
        total += len(problems)
        print(f"{q}: {'ok' if not problems else str(len(problems)) + ' problem(s)'}")
        for p in problems:
            print("  " + p)
    sys.exit(1 if total else 0)


if __name__ == "__main__":
    main()
